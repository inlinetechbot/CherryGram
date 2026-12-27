package org.telegram.ui;

import static org.telegram.messenger.LocaleController.getString;

import android.content.Context;
import android.text.InputType;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.Toast;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.LocaleController;
import org.telegram.messenger.NotificationCenter;
import org.telegram.messenger.NotificationsController;
import org.telegram.messenger.R;
import org.telegram.messenger.UserConfig;
import org.telegram.messenger.UserObject;
import org.telegram.messenger.utils.ModConfig;
import org.telegram.tgnet.ConnectionsManager;
import org.telegram.tgnet.TLRPC;
import org.telegram.ui.ActionBar.ActionBar;
import org.telegram.ui.ActionBar.ActionBarMenu;
import org.telegram.ui.ActionBar.ActionBarMenuItem;
import org.telegram.ui.ActionBar.AlertDialog;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.ActionBar.ThemeDescription;
import org.telegram.ui.Components.EditTextBoldCursor;
import org.telegram.ui.Components.LayoutHelper;
import org.telegram.ui.Components.UItem;
import org.telegram.ui.Components.UniversalAdapter;
import org.telegram.ui.Components.UniversalRecyclerView;

import java.util.ArrayList;
import java.util.Locale;

/** Manage ON/OFF state, search, filters, and labels for up to 100 logged-in accounts without logging out. */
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
        int found = 0;
        boolean hidePhone = ModConfig.isHidePhoneNumber();
        for (int a = 0; a < UserConfig.MAX_ACCOUNT_COUNT; a++) {
            UserConfig uc = UserConfig.getInstance(a);
            if (!uc.isClientActivated()) {
                continue;
            }
            boolean isEnabled = ModConfig.isAccountEnabled(a);
            if (filterMode == FILTER_ON && !isEnabled) {
                continue;
            }
            if (filterMode == FILTER_OFF && isEnabled) {
                continue;
            }
            TLRPC.User user = uc.getCurrentUser();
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

            found++;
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
            items.add(UItem.asButtonCheck(a + 1, title, sub.toString())
                    .setChecked(isEnabled));
        }
        items.add(UItem.asShadow(getString(R.string.CherryGramAccountManagerInfo) + " (Long-press account to add label)"));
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
            return;
        }
        int slot = item.id - 1;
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
        listView.adapter.update(true);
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
        int slot = item.id - 1;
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
        container.setPadding(AndroidUtilities.dp(20), AndroidUtilities.dp(8), AndroidUtilities.dp(20), 0);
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
}
