package org.telegram.ui;

import static org.telegram.messenger.LocaleController.getString;

import android.content.Context;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.Toast;

import org.telegram.messenger.NotificationCenter;
import org.telegram.messenger.NotificationsController;
import org.telegram.messenger.R;
import org.telegram.messenger.UserConfig;
import org.telegram.messenger.UserObject;
import org.telegram.messenger.utils.ModConfig;
import org.telegram.tgnet.ConnectionsManager;
import org.telegram.tgnet.TLRPC;
import org.telegram.ui.ActionBar.ActionBar;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.ActionBar.ThemeDescription;
import org.telegram.ui.Components.LayoutHelper;
import org.telegram.ui.Components.UItem;
import org.telegram.ui.Components.UniversalAdapter;
import org.telegram.ui.Components.UniversalRecyclerView;

import java.util.ArrayList;

/** Manage ON/OFF state for up to 100 logged-in accounts without logging out. */
public class CherryGramAccountsActivity extends BaseFragment {

    private UniversalRecyclerView listView;

    @Override
    public View createView(Context context) {
        actionBar.setBackButtonDrawable(new org.telegram.ui.ActionBar.BackDrawable(false));
        actionBar.setAllowOverlayTitle(true);
        actionBar.setTitle(getString(R.string.CherryGramAccountManager));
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
        listView = new UniversalRecyclerView(this, this::fillItems, this::onClick, null);
        contentView.addView(listView, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.MATCH_PARENT, Gravity.FILL));
        return fragmentView = contentView;
    }

    private void fillItems(ArrayList<UItem> items, UniversalAdapter adapter) {
        items.add(UItem.asHeader(getString(R.string.CherryGramAccountsHeader)));
        int found = 0;
        for (int a = 0; a < UserConfig.MAX_ACCOUNT_COUNT; a++) {
            UserConfig uc = UserConfig.getInstance(a);
            if (!uc.isClientActivated()) {
                continue;
            }
            found++;
            TLRPC.User user = uc.getCurrentUser();
            String name = user != null ? UserObject.getUserName(user) : "";
            if (TextUtils.isEmpty(name)) {
                name = "Account #" + (a + 1);
            }
            if (a == currentAccount) {
                name = name + " (" + getString(R.string.CherryGramAccountActiveTag) + ")";
            }
            String username = user != null ? UserObject.getPublicUsername(user) : null;
            long uid = uc.getClientUserId();
            StringBuilder sub = new StringBuilder();
            sub.append("ID: ").append(uid);
            if (!TextUtils.isEmpty(username)) {
                sub.append(" · @").append(username);
            } else if (user != null && !TextUtils.isEmpty(user.phone)) {
                sub.append(" · +").append(user.phone);
            }
            items.add(UItem.asButtonCheck(a + 1, name, sub.toString())
                    .setChecked(ModConfig.isAccountEnabled(a)));
        }
        if (found == 0) {
            items.add(UItem.asShadow(getString(R.string.CherryGramAccountManagerInfo)));
        } else {
            items.add(UItem.asShadow(getString(R.string.CherryGramAccountManagerInfo)));
        }
    }

    private void onClick(UItem item, View view, int position, float x, float y) {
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
