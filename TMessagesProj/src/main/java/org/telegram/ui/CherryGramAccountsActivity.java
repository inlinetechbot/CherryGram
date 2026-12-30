package org.telegram.ui;

import static org.telegram.messenger.AndroidUtilities.dp;
import static org.telegram.messenger.LocaleController.getString;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffColorFilter;
import android.text.InputType;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.NotificationCenter;
import org.telegram.messenger.NotificationsController;
import org.telegram.messenger.R;
import org.telegram.messenger.UserConfig;
import org.telegram.messenger.UserObject;
import org.telegram.messenger.utils.ModConfig;
import org.telegram.tgnet.ConnectionsManager;
import org.telegram.tlgen.*;
import org.telegram.ui.ActionBar.ActionBar;
import org.telegram.ui.ActionBar.ActionBarMenu;
import org.telegram.ui.ActionBar.ActionBarMenuItem;
import org.telegram.ui.ActionBar.AlertDialog;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.ActionBar.ThemeDescription;
import org.telegram.ui.Components.EditTextBoldCursor;
import org.telegram.ui.Components.LayoutHelper;
import org.telegram.ui.Components.Switch;
import org.telegram.ui.Components.UItem;
import org.telegram.ui.Components.UniversalAdapter;
import org.telegram.ui.Components.UniversalRecyclerView;

import java.util.ArrayList;
import java.util.Locale;

/** Manage ON/OFF state, per-account notification mute toggle, search, filters, and labels for up to 100 accounts. */
public class CherryGramAccountsActivity extends BaseFragment {

    private static final int MENU_SEARCH = 1;
    private static final int ID_FILTER = 1001;
    private static final int ID_ENABLE_ALL = 1002;
    private static final int ID_PAUSE_OTHERS = 1003;

    private static final int FILTER_ALL = 0;
    private static final int FILTER_ON = 1;
    private static final int FILTER_OFF = 2;

    private UniversalRecyclerView listView;
    private String searchQuery = "";
    private int filterMode = FILTER_ALL;
    private final AccountToggleCell[] cachedCells = new AccountToggleCell[UserConfig.MAX_ACCOUNT_COUNT];

    @Override
    public View createView(Context context) {
        actionBar.setBackButtonDrawable(new org.telegram.ui.ActionBar.BackDrawable(false));
        actionBar.setAllowOverlayTitle(true);
        actionBar.setTitle(getString(R.string.CherryGramAccountManager));

        ActionBarMenu menu = actionBar.createMenu();
        ActionBarMenuItem searchItem = menu.addItem(MENU_SEARCH, R.drawable.outline_header_search);
        searchItem.setContentDescription(getString(R.string.Search));
        searchItem.setIsSearchField(true).setActionBarMenuItemSearchListener(new ActionBarMenuItem.ActionBarMenuItemSearchListener() {
            @Override
            public void onSearchExpand() {
                searchQuery = "";
                if (listView != null) {
                    listView.adapter.update(true);
                }
            }

            @Override
            public void onSearchCollapse() {
                searchQuery = "";
                if (listView != null) {
                    listView.adapter.update(true);
                }
            }

            @Override
            public void onTextChanged(EditText editText) {
                searchQuery = editText.getText().toString().trim().toLowerCase(Locale.ROOT);
                if (listView != null) {
                    listView.adapter.update(true);
                }
            }
        });
        searchItem.setSearchFieldHint(getString(R.string.CherryGramAccountSearchHint));

        actionBar.setActionBarMenuOnItemClick(new ActionBar.ActionBarMenuOnItemClick() {
            @Override
            public void onItemClick(int id) {
                if (id == -1) {
                    finishFragment();
                }
            }
        });

        FrameLayout contentView = new FrameLayout(context);
        contentView.setBackgroundColor(Theme.getColor(Theme.key_windowBackgroundGray, resourceProvider));
        listView = new UniversalRecyclerView(this, this::fillItems, this::onClick, this::onLongClick);
        contentView.addView(listView, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.MATCH_PARENT, Gravity.FILL));
        return fragmentView = contentView;
    }

    private void fillItems(ArrayList<UItem> items, UniversalAdapter adapter) {
        if (TextUtils.isEmpty(searchQuery)) {
            items.add(UItem.asButton(ID_FILTER, R.drawable.msg_viewreplies, getString(R.string.CherryGramAccountFilter), getFilterLabel()));
            items.add(UItem.asButton(ID_ENABLE_ALL, getString(R.string.CherryGramAccountEnableAll)));
            items.add(UItem.asButton(ID_PAUSE_OTHERS, getString(R.string.CherryGramAccountDisableOthers)));
            items.add(UItem.asShadow(null));
        }

        items.add(UItem.asHeader(getString(R.string.CherryGramAccountsHeader)));
        boolean hidePhone = ModConfig.isHidePhoneNumber();
        Context context = getContext();
        for (int a = 0; a < UserConfig.MAX_ACCOUNT_COUNT; a++) {
            UserConfig uc = UserConfig.getInstance(a);
            if (!uc.isClientActivated()) {
                continue;
            }
            boolean isEnabled = ModConfig.isAccountEnabled(a);
            boolean isMuted = ModConfig.isAccountMuted(a);
            if (filterMode == FILTER_ON && !isEnabled) {
                continue;
            }
            if (filterMode == FILTER_OFF && isEnabled) {
                continue;
            }
            TLGen_User user = uc.getCurrentUser();
            String rawName = user != null ? UserObject.getUserName(user) : "";
            if (TextUtils.isEmpty(rawName)) {
                rawName = "Account #" + (a + 1);
            }
            String username = user != null ? UserObject.getPublicUsername(user) : null;
            long uid = uc.getClientUserId();
            String label = ModConfig.getAccountLabel(uid);

            if (!TextUtils.isEmpty(searchQuery)) {
                String haystack = (rawName + " " + uid + " " + (username == null ? "" : "@" + username) + " " + label
                        + (!hidePhone && user != null && user.phone != null ? " +" + user.phone : "")).toLowerCase(Locale.ROOT);
                if (!haystack.contains(searchQuery)) {
                    continue;
                }
            }

            String title = rawName;
            if (a == currentAccount) {
                title = title + " (" + getString(R.string.CherryGramAccountActiveTag) + ")";
            }
            StringBuilder sub = new StringBuilder();
            if (!TextUtils.isEmpty(label)) {
                sub.append("[").append(label).append("] · ");
            }
            sub.append("ID: ").append(uid);
            if (!TextUtils.isEmpty(username)) {
                sub.append(" · @").append(username);
            } else if (!hidePhone && user != null && !TextUtils.isEmpty(user.phone)) {
                sub.append(" · +").append(user.phone);
            }
            if (context != null) {
                AccountToggleCell cell = cachedCells[a];
                if (cell == null || cell.getContext() != context) {
                    cell = new AccountToggleCell(context);
                    cachedCells[a] = cell;
                }
                final int slotIndex = a;
                cell.bind(title, sub.toString(), isEnabled, isMuted,
                        v -> toggleAccountEnabled(slotIndex),
                        v -> toggleAccountMuted(slotIndex),
                        v -> openLabelEditor(slotIndex));
                items.add(UItem.asCustom(a + 1, cell));
            }
        }
        items.add(UItem.asShadow(getString(R.string.CherryGramAccountManagerInfo) + " (Tap bell icon to mute notifications; long-press account to add label)"));
    }

    private String getFilterLabel() {
        switch (filterMode) {
            case FILTER_ON:
                return getString(R.string.CherryGramAccountFilterOn);
            case FILTER_OFF:
                return getString(R.string.CherryGramAccountFilterOff);
            default:
                return getString(R.string.CherryGramAccountFilterAll);
        }
    }

    private void onClick(UItem item, View view, int position, float x, float y) {
        if (item.id == ID_FILTER) {
            filterMode = (filterMode + 1) % 3;
            listView.adapter.update(true);
            return;
        }
        if (item.id == ID_ENABLE_ALL) {
            setAllAccountsEnabled(true);
            return;
        }
        if (item.id == ID_PAUSE_OTHERS) {
            setAllAccountsEnabled(false);
        }
    }

    private void toggleAccountMuted(int slot) {
        if (!UserConfig.isValidAccount(slot) || !UserConfig.getInstance(slot).isClientActivated()) {
            return;
        }
        boolean nextMuted = !ModConfig.isAccountMuted(slot);
        ModConfig.setAccountMuted(slot, nextMuted);
        if (nextMuted) {
            NotificationsController.getInstance(slot).cancelAllNotificationsForDisabledAccount();
        }
        if (getContext() != null) {
            Toast.makeText(getContext(), getString(nextMuted ? R.string.CherryGramAccountMutedToast : R.string.CherryGramAccountUnmutedToast), Toast.LENGTH_SHORT).show();
        }
        if (cachedCells[slot] != null) {
            cachedCells[slot].setMutedState(nextMuted);
        }
        if (listView != null) {
            listView.adapter.update(false);
        }
    }

    private void toggleAccountEnabled(int slot) {
        if (!UserConfig.isValidAccount(slot) || !UserConfig.getInstance(slot).isClientActivated()) {
            return;
        }
        boolean currentlyEnabled = ModConfig.isAccountEnabled(slot);
        if (currentlyEnabled) {
            if (ModConfig.getEnabledActivatedAccountCount() <= 1) {
                if (getContext() != null) {
                    Toast.makeText(getContext(), getString(R.string.CherryGramAccountLastError), Toast.LENGTH_SHORT).show();
                }
                return;
            }
            ModConfig.setAccountEnabled(slot, false);
            ConnectionsManager.getInstance(slot).setAppPaused(true, false);
            NotificationsController.getInstance(slot).cancelAllNotificationsForDisabledAccount();
            if (slot == currentAccount) {
                int next = ModConfig.getFirstEnabledActivatedAccount(slot);
                if (next >= 0 && LaunchActivity.instance != null) {
                    LaunchActivity.instance.switchToAccount(next, true);
                }
            }
        } else {
            ModConfig.setAccountEnabled(slot, true);
            ConnectionsManager.getInstance(slot).setAppPaused(false, false);
        }
        NotificationCenter.getGlobalInstance().postNotificationName(NotificationCenter.mainUserInfoChanged);
        if (listView != null) {
            listView.adapter.update(true);
        }
    }

    private void setAllAccountsEnabled(boolean enableAll) {
        for (int a = 0; a < UserConfig.MAX_ACCOUNT_COUNT; a++) {
            if (!UserConfig.getInstance(a).isClientActivated()) {
                continue;
            }
            if (enableAll) {
                ModConfig.setAccountEnabled(a, true);
                ConnectionsManager.getInstance(a).setAppPaused(false, false);
            } else if (a != currentAccount) {
                ModConfig.setAccountEnabled(a, false);
                ConnectionsManager.getInstance(a).setAppPaused(true, false);
                NotificationsController.getInstance(a).cancelAllNotificationsForDisabledAccount();
            }
        }
        NotificationCenter.getGlobalInstance().postNotificationName(NotificationCenter.mainUserInfoChanged);
        listView.adapter.update(true);
    }

    private boolean onLongClick(UItem item, View view, int position, float x, float y) {
        return openLabelEditor(item.id - 1);
    }

    private boolean openLabelEditor(int slot) {
        if (slot < 0 || !UserConfig.isValidAccount(slot) || !UserConfig.getInstance(slot).isClientActivated()) {
            return false;
        }
        long uid = UserConfig.getInstance(slot).getClientUserId();
        if (uid == 0 || getContext() == null) {
            return false;
        }
        EditTextBoldCursor editText = new EditTextBoldCursor(getContext());
        editText.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_WORDS);
        editText.setHint(getString(R.string.CherryGramAccountLabelHint));
        editText.setText(ModConfig.getAccountLabel(uid));
        editText.setTextColor(Theme.getColor(Theme.key_dialogTextBlack, resourceProvider));
        editText.setHintTextColor(Theme.getColor(Theme.key_dialogTextHint, resourceProvider));
        editText.setSelection(editText.length());

        FrameLayout container = new FrameLayout(getContext());
        container.setPadding(dp(20), dp(8), dp(20), 0);
        container.addView(editText, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));

        new AlertDialog.Builder(getContext(), resourceProvider)
                .setTitle(getString(R.string.CherryGramAccountLabel))
                .setView(container)
                .setPositiveButton(getString(R.string.Save), (d, w) -> {
                    ModConfig.setAccountLabel(uid, editText.getText().toString());
                    listView.adapter.update(true);
                })
                .setNeutralButton(getString(R.string.Clear), (d, w) -> {
                    ModConfig.setAccountLabel(uid, "");
                    listView.adapter.update(true);
                })
                .setNegativeButton(getString(R.string.Cancel), null)
                .show();
        return true;
    }

    @Override
    public void onResume() {
        super.onResume();
        if (listView != null) {
            listView.adapter.update(false);
        }
    }

    @Override
    public ArrayList<ThemeDescription> getThemeDescriptions() {
        ArrayList<ThemeDescription> descriptions = new ArrayList<>();
        ThemeDescription.ThemeDescriptionDelegate delegate = () -> {
            if (listView != null) {
                listView.adapter.notifyDataSetChanged();
                listView.invalidate();
            }
        };
        descriptions.add(new ThemeDescription(fragmentView, ThemeDescription.FLAG_BACKGROUND, null, null, null, delegate, Theme.key_windowBackgroundGray));
        descriptions.add(new ThemeDescription(actionBar, ThemeDescription.FLAG_BACKGROUND, null, null, null, null, Theme.key_actionBarDefault));
        descriptions.add(new ThemeDescription(actionBar, ThemeDescription.FLAG_AB_ITEMSCOLOR, null, null, null, null, Theme.key_actionBarDefaultIcon));
        descriptions.add(new ThemeDescription(actionBar, ThemeDescription.FLAG_AB_TITLECOLOR, null, null, null, null, Theme.key_actionBarDefaultTitle));
        descriptions.add(new ThemeDescription(actionBar, ThemeDescription.FLAG_AB_SELECTORCOLOR, null, null, null, null, Theme.key_actionBarDefaultSelector));
        descriptions.add(new ThemeDescription(listView, ThemeDescription.FLAG_LISTGLOWCOLOR, null, null, null, null, Theme.key_actionBarDefault));
        descriptions.add(new ThemeDescription(listView, ThemeDescription.FLAG_SELECTOR, null, null, null, null, Theme.key_listSelector));
        return descriptions;
    }

    private final class AccountToggleCell extends FrameLayout {
        private final TextView titleView;
        private final TextView subtitleView;
        private final ImageView muteButton;
        private final View dividerView;
        private final Switch switchView;
        private final Paint bottomDividerPaint = new Paint(Paint.ANTI_ALIAS_FLAG);

        AccountToggleCell(Context context) {
            super(context);
            setWillNotDraw(false);
            setBackground(Theme.getSelectorDrawable(true));

            LinearLayout textLayout = new LinearLayout(context);
            textLayout.setOrientation(LinearLayout.VERTICAL);
            addView(textLayout, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, Gravity.CENTER_VERTICAL | Gravity.LEFT, 20, 10, 128, 10));

            titleView = new TextView(context);
            titleView.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 16);
            titleView.setLines(1);
            titleView.setMaxLines(1);
            titleView.setSingleLine(true);
            titleView.setEllipsize(TextUtils.TruncateAt.END);
            titleView.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteBlackText, resourceProvider));
            textLayout.addView(titleView, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));

            subtitleView = new TextView(context);
            subtitleView.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 13);
            subtitleView.setLines(1);
            subtitleView.setMaxLines(1);
            subtitleView.setSingleLine(true);
            subtitleView.setEllipsize(TextUtils.TruncateAt.END);
            subtitleView.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteGrayText2, resourceProvider));
            textLayout.addView(subtitleView, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 0, 2, 0, 0));

            muteButton = new ImageView(context);
            muteButton.setScaleType(ImageView.ScaleType.CENTER);
            muteButton.setBackground(Theme.createSelectorDrawable(Theme.getColor(Theme.key_listSelector, resourceProvider), 1));
            addView(muteButton, LayoutHelper.createFrame(44, 44, Gravity.CENTER_VERTICAL | Gravity.RIGHT, 0, 0, 74, 0));

            dividerView = new View(context);
            dividerView.setBackgroundColor(Theme.getColor(Theme.key_divider, resourceProvider));
            addView(dividerView, LayoutHelper.createFrame(1, 24, Gravity.CENTER_VERTICAL | Gravity.RIGHT, 0, 0, 68, 0));

            switchView = new Switch(context, resourceProvider);
            switchView.setColors(Theme.key_switchTrack, Theme.key_switchTrackChecked, Theme.key_windowBackgroundWhite, Theme.key_windowBackgroundWhite);
            addView(switchView, LayoutHelper.createFrame(37, 20, Gravity.CENTER_VERTICAL | Gravity.RIGHT, 0, 0, 20, 0));
        }

        void bind(String title, String subtitle, boolean enabled, boolean muted,
                  View.OnClickListener onToggleClick,
                  View.OnClickListener onMuteClick,
                  View.OnLongClickListener onLongClickListener) {
            titleView.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteBlackText, resourceProvider));
            subtitleView.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteGrayText2, resourceProvider));
            dividerView.setBackgroundColor(Theme.getColor(Theme.key_divider, resourceProvider));
            titleView.setText(title);
            subtitleView.setText(subtitle);
            switchView.setChecked(enabled, false);
            setMutedState(muted);
            setOnClickListener(onToggleClick);
            muteButton.setOnClickListener(onMuteClick);
            setOnLongClickListener(onLongClickListener);
        }

        void setMutedState(boolean muted) {
            muteButton.setImageResource(muted ? R.drawable.notifications_off : R.drawable.notifications_on);
            int color = muted
                    ? Theme.getColor(Theme.key_text_RedRegular, resourceProvider)
                    : Theme.getColor(Theme.key_windowBackgroundWhiteGrayIcon, resourceProvider);
            muteButton.setColorFilter(new PorterDuffColorFilter(color, PorterDuff.Mode.MULTIPLY));
            muteButton.setContentDescription(getString(muted ? R.string.CherryGramUnmuteNotifications : R.string.CherryGramMuteNotifications));
        }

        @Override
        protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
            super.onMeasure(MeasureSpec.makeMeasureSpec(MeasureSpec.getSize(widthMeasureSpec), MeasureSpec.EXACTLY), MeasureSpec.makeMeasureSpec(dp(64), MeasureSpec.EXACTLY));
        }

        @Override
        protected void onDraw(Canvas canvas) {
            super.onDraw(canvas);
            bottomDividerPaint.setColor(Theme.getColor(Theme.key_divider, resourceProvider));
            canvas.drawLine(dp(20), getMeasuredHeight() - 1, getMeasuredWidth(), getMeasuredHeight() - 1, bottomDividerPaint);
        }
    }
}
