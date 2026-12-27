package org.telegram.messenger;

import android.content.ContentValues;
import android.content.Context;
import android.content.SharedPreferences;
import android.database.Cursor;
import android.database.sqlite.SQLiteOpenHelper;
import android.text.TextUtils;

import org.telegram.SQLite.SQLiteCursor;
import org.telegram.tgnet.NativeByteBuffer;
import org.telegram.tgnet.TLRPC;

import java.util.ArrayList;
import java.util.Locale;

/**
 * Account-isolated local archive of pre-edit message text snapshots.
 * Uses its own standalone SQLite database so core Telegram database migrations stay untouched.
 */
public final class EditedMessagesArchive {
    private static final int DATABASE_VERSION = 1;
    private static final Object instancesLock = new Object();
    private static final EditedMessagesArchive[] instances = new EditedMessagesArchive[UserConfig.MAX_ACCOUNT_COUNT];

    public static final class EditEntry {
        public final String oldText;
        public final long editedAtSeconds;

        EditEntry(String oldText, long editedAtSeconds) {
            this.oldText = oldText;
            this.editedAtSeconds = editedAtSeconds;
        }
    }

    public static EditedMessagesArchive getInstance(int account) {
        long userId = UserConfig.getInstance(account).getClientUserId();
        synchronized (instancesLock) {
            EditedMessagesArchive instance = instances[account];
            if (instance == null || instance.ownerUserId != userId) {
                if (instance != null) {
                    instance.helper.close();
                }
                instance = new EditedMessagesArchive(account, userId);
                instances[account] = instance;
            }
            return instance;
        }
    }

    private final int account;
    private final long ownerUserId;
    private final ArchiveDatabase helper;
    private final SharedPreferences preferences;

    private EditedMessagesArchive(int account, long ownerUserId) {
        this.account = account;
        this.ownerUserId = ownerUserId;
        Context context = ApplicationLoader.applicationContext;
        String identity = Long.toUnsignedString(ownerUserId == 0 ? -(account + 1L) : ownerUserId);
        helper = new ArchiveDatabase(context, "cherrygram_edited_messages_" + identity + ".db");
        preferences = context.getSharedPreferences("cherrygram_edited_messages", Context.MODE_PRIVATE);
    }

    private String enabledKey() {
        return "enabled_" + ownerUserId;
    }

    public boolean isEnabled() {
        return ownerUserId != 0 && preferences.getBoolean(enabledKey(), false);
    }

    public void setEnabled(boolean value) {
        if (ownerUserId == 0) {
            return;
        }
        preferences.edit().putBoolean(enabledKey(), value).apply();
    }

    /** Must be called right before MessagesStorage.putMessages overwrites edited messages. */
    public void captureBeforeEdit(long dialogId, ArrayList<TLRPC.Message> editedMessages) {
        if (!isEnabled() || editedMessages == null || editedMessages.isEmpty()) {
            return;
        }
        final ArrayList<TLRPC.Message> snapshot = new ArrayList<>(editedMessages);
        MessagesStorage storage = MessagesStorage.getInstance(account);
        storage.getStorageQueue().postRunnable(() -> {
            org.telegram.SQLite.SQLiteDatabase tgDb = storage.getDatabase();
            if (tgDb == null) {
                return;
            }
            for (int i = 0; i < snapshot.size(); i++) {
                TLRPC.Message newMsg = snapshot.get(i);
                if (newMsg == null || newMsg.id <= 0) {
                    continue;
                }
                SQLiteCursor cursor = null;
                try {
                    cursor = tgDb.queryFinalized(String.format(Locale.US,
                            "SELECT data FROM messages_v2 WHERE uid = %d AND mid = %d LIMIT 1",
                            dialogId, newMsg.id));
                    if (cursor.next()) {
                        NativeByteBuffer data = cursor.byteBufferValue(0);
                        if (data != null) {
                            try {
                                TLRPC.Message oldMsg = TLRPC.Message.TLdeserialize(data, data.readInt32(false), false);
                                if (oldMsg != null && !TextUtils.isEmpty(oldMsg.message)
                                        && !TextUtils.equals(oldMsg.message, newMsg.message)) {
                                    long editedAt = newMsg.edit_date > 0 ? newMsg.edit_date : (System.currentTimeMillis() / 1000L);
                                    saveSnapshot(dialogId, newMsg.id, oldMsg.message, editedAt);
                                }
                            } finally {
                                data.reuse();
                            }
                        }
                    }
                } catch (Exception e) {
                    FileLog.e(e);
                } finally {
                    if (cursor != null) {
                        cursor.dispose();
                    }
                }
            }
        });
    }

    private synchronized void saveSnapshot(long dialogId, int messageId, String oldText, long editedAt) {
        android.database.sqlite.SQLiteDatabase db = helper.getWritableDatabase();
        try (Cursor c = db.rawQuery(
                "SELECT old_text FROM edited_messages WHERE dialog_id = ? AND message_id = ? ORDER BY id DESC LIMIT 1",
                new String[]{String.valueOf(dialogId), String.valueOf(messageId)})) {
            if (c.moveToFirst() && TextUtils.equals(c.getString(0), oldText)) {
                return;
            }
        } catch (Exception e) {
            FileLog.e(e);
        }
        ContentValues values = new ContentValues();
        values.put("dialog_id", dialogId);
        values.put("message_id", messageId);
        values.put("old_text", oldText);
        values.put("edited_at", editedAt);
        db.insert("edited_messages", null, values);
    }

    public void getEditHistory(long dialogId, int messageId, Utilities.Callback<ArrayList<EditEntry>> onResult) {
        Utilities.globalQueue.postRunnable(() -> {
            ArrayList<EditEntry> entries = new ArrayList<>();
            synchronized (this) {
                android.database.sqlite.SQLiteDatabase db = helper.getReadableDatabase();
                try (Cursor c = db.rawQuery(
                        "SELECT old_text, edited_at FROM edited_messages WHERE dialog_id = ? AND message_id = ? ORDER BY id DESC",
                        new String[]{String.valueOf(dialogId), String.valueOf(messageId)})) {
                    while (c.moveToNext()) {
                        entries.add(new EditEntry(c.getString(0), c.getLong(1)));
                    }
                } catch (Exception e) {
                    FileLog.e(e);
                }
            }
            if (onResult != null) {
                AndroidUtilities.runOnUIThread(() -> onResult.run(entries));
            }
        });
    }

    public void clearAll(Runnable onDone) {
        Utilities.globalQueue.postRunnable(() -> {
            synchronized (this) {
                try {
                    helper.getWritableDatabase().delete("edited_messages", null, null);
                } catch (Exception e) {
                    FileLog.e(e);
                }
            }
            if (onDone != null) {
                AndroidUtilities.runOnUIThread(onDone);
            }
        });
    }

    private static final class ArchiveDatabase extends SQLiteOpenHelper {
        ArchiveDatabase(Context context, String name) {
            super(context, name, null, DATABASE_VERSION);
        }

        @Override
        public void onCreate(android.database.sqlite.SQLiteDatabase db) {
            db.execSQL("CREATE TABLE IF NOT EXISTS edited_messages("
                    + "id INTEGER PRIMARY KEY AUTOINCREMENT,"
                    + "dialog_id INTEGER NOT NULL,"
                    + "message_id INTEGER NOT NULL,"
                    + "old_text TEXT NOT NULL,"
                    + "edited_at INTEGER NOT NULL)");
            db.execSQL("CREATE INDEX IF NOT EXISTS idx_edited_msg ON edited_messages(dialog_id, message_id)");
        }

        @Override
        public void onUpgrade(android.database.sqlite.SQLiteDatabase db, int oldVersion, int newVersion) {
        }
    }
}
