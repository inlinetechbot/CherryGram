package org.telegram.ui;

import static org.telegram.messenger.AndroidUtilities.dp;
import static org.telegram.messenger.LocaleController.getString;

import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageInfo;
import android.graphics.Typeface;
import android.net.Uri;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.core.content.pm.PackageInfoCompat;

import org.telegram.messenger.BuildVars;
import org.telegram.messenger.DeletedMessagesArchive;
import org.telegram.messenger.GhostModeController;
import org.telegram.messenger.LocaleController;
import org.telegram.messenger.MessagesController;
import org.telegram.messenger.R;
import org.telegram.messenger.SharedConfig;
import org.telegram.messenger.UserConfig;
import org.telegram.messenger.browser.Browser;
import org.telegram.messenger.utils.ModConfig;
import org.telegram.ui.ActionBar.ActionBar;
import org.telegram.ui.ActionBar.AlertDialog;
import org.telegram.ui.ActionBar.BackDrawable;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.ActionBar.EmojiThemes;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.ActionBar.ThemeDescription;
import org.telegram.ui.Components.IconBackgroundColors;
import org.telegram.ui.Components.LayoutHelper;
import org.telegram.ui.Components.UItem;
import org.telegram.ui.Components.UniversalAdapter;
import org.telegram.ui.Components.UniversalRecyclerView;

import java.util.ArrayList;

/** The account-scoped home for CherryGram features, themes, bots, and about links. */
public class CherryGramFeaturesActivity extends BaseFragment {

    private static final int ID_THEME = 1;
    private static final int ID_ACCOUNT_MANAGER = 2;
    private static final int ID_GHOST_MODE = 3;
    private static final int ID_SEEN_ON_REPLY = 4;
    private static final int ID_KEEP_DELETED = 5;
    private static final int ID_CLEAR_DELETED = 6;
    private static final int ID_NO_MIC_BLINK = 7;
    private static final int ID_SELECTED_AUDIO = 8;
    private static final int ID_VOICE_EFFECTS = 9;
    private static final int ID_BOT_MANAGEMENT = 10;
    private static final int ID_BOT_CHERRY_MUSIC = 11;
    private static final int ID_BOT_COFFEE_MUSIC = 12;
    private static final int ID_CHANNEL_UPDATES = 13;
    private static final int ID_CHANNEL_SUPPORT = 14;
    private static final int ID_OWNER_1 = 15;
    private static final int ID_OWNER_2 = 16;
    private static final int ID_WEBSITE = 17;
    private static final int ID_PRIVACY_POLICY = 18;
    private static final int ID_EMAIL = 19;

    private static final String WEBSITE_URL = "https://inlinetechbot.github.io/CherryGram/";
    private static final String PRIVACY_URL = "https://github.com/inlinetechbot/CherryGram/blob/main/PRIVACY.md";
    private static final String SUPPORT_EMAIL = "cherrybots451@gmail.com";

    private UniversalRecyclerView listView;
    private LinearLayout aboutHeaderView;
    private TextView aboutTitleView;
    private TextView aboutVersionView;
    private LinearLayout companyHeaderView;
    private TextView companyTitleView;
    private TextView companyDescView;

    @Override
    public View createView(Context context) {
        actionBar.setBackButtonDrawable(new BackDrawable(false));
        actionBar.setAllowOverlayTitle(true);
        actionBar.setTitle(getString(R.string.CherryGramFeatures));
        actionBar.setActionBarMenuOnItemClick(new ActionBar.ActionBarMenuOnItemClick() {
            @Override
            public void onItemClick(int id) {
                if (id == -1) {
                    finishFragment();
                }
            }
        });

        aboutHeaderView = buildAboutHeader(context);
        companyHeaderView = buildCompanyHeader(context);

        FrameLayout contentView = new FrameLayout(context);
        contentView.setBackgroundColor(Theme.getColor(Theme.key_windowBackgroundGray, resourceProvider));
        listView = new UniversalRecyclerView(this, this::fillItems, this::onClick, this::onLongClick);
        contentView.addView(listView, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.MATCH_PARENT, Gravity.FILL));
        return fragmentView = contentView;
    }

    private LinearLayout buildAboutHeader(Context context) {
        LinearLayout container = new LinearLayout(context);
        container.setOrientation(LinearLayout.VERTICAL);
        container.setGravity(Gravity.CENTER_HORIZONTAL);
        container.setPadding(dp(20), dp(18), dp(20), dp(18));

        ImageView logo = new ImageView(context);
        logo.setImageResource(R.mipmap.ic_launcher_round);
        logo.setScaleType(ImageView.ScaleType.FIT_CENTER);
        container.addView(logo, LayoutHelper.createLinear(88, 88, Gravity.CENTER_HORIZONTAL, 0, 0, 0, 10));

        aboutTitleView = new TextView(context);
        aboutTitleView.setText(getString(R.string.AppName));
        aboutTitleView.setTextSize(20);
        aboutTitleView.setTypeface(Typeface.DEFAULT_BOLD);
        aboutTitleView.setGravity(Gravity.CENTER);
        aboutTitleView.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteBlackText, resourceProvider));
        container.addView(aboutTitleView, LayoutHelper.createLinear(LayoutHelper.WRAP_CONTENT, LayoutHelper.WRAP_CONTENT, Gravity.CENTER_HORIZONTAL, 0, 0, 0, 4));

        aboutVersionView = new TextView(context);
        aboutVersionView.setText(getFormattedVersion(context));
        aboutVersionView.setTextSize(13);
        aboutVersionView.setGravity(Gravity.CENTER);
        aboutVersionView.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteGrayText2, resourceProvider));
        container.addView(aboutVersionView, LayoutHelper.createLinear(LayoutHelper.WRAP_CONTENT, LayoutHelper.WRAP_CONTENT, Gravity.CENTER_HORIZONTAL));

        return container;
    }

    private LinearLayout buildCompanyHeader(Context context) {
        LinearLayout container = new LinearLayout(context);
        container.setOrientation(LinearLayout.VERTICAL);
        container.setPadding(dp(20), dp(14), dp(20), dp(14));
        container.setBackgroundColor(Theme.getColor(Theme.key_windowBackgroundWhite, resourceProvider));

        companyTitleView = new TextView(context);
        companyTitleView.setText(getString(R.string.CherryGramCompanyName));
        companyTitleView.setTextSize(17);
        companyTitleView.setTypeface(Typeface.DEFAULT_BOLD);
        companyTitleView.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteBlackText, resourceProvider));
        container.addView(companyTitleView, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 0, 0, 0, 6));

        companyDescView = new TextView(context);
        companyDescView.setText(getString(R.string.CherryGramCompanyInfo));
        companyDescView.setTextSize(14);
        companyDescView.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteGrayText, resourceProvider));
        container.addView(companyDescView, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));

        return container;
    }

    private String getFormattedVersion(Context context) {
        String versionName = BuildVars.BUILD_VERSION_STRING;
        long versionCode = 0;
        try {
            PackageInfo info = context.getPackageManager().getPackageInfo(context.getPackageName(), 0);
            if (info != null) {
                if (info.versionName != null) {
                    versionName = info.versionName;
                }
                versionCode = PackageInfoCompat.getLongVersionCode(info);
            }
        } catch (Exception ignore) {
        }
        return versionCode > 0
                ? LocaleController.formatString(R.string.CherryGramVersionCode, versionName, versionCode)
                : LocaleController.formatString(R.string.CherryGramUpdateVersion, versionName);
    }

    private void fillItems(ArrayList<UItem> items, UniversalAdapter adapter) {
        // Theme & UI
        items.add(UItem.asHeader(getString(R.string.CherryGramThemeSection)));
        items.add(UItem.asButton(ID_THEME, R.drawable.msg_theme, getString(R.string.CherryGramTheme), getCherryThemeName()));
        items.add(UItem.asShadow(getString(R.string.CherryGramThemeInfo)));

        // Accounts (100 slots ON/OFF)
        items.add(UItem.asHeader(getString(R.string.CherryGramAccountsHeader)));
        int totalActivated = UserConfig.getActivatedAccountsCount();
        int activeEnabled = ModConfig.getEnabledActivatedAccountCount();
        String accountSummary = LocaleController.formatString(R.string.CherryGramAccountsSummary, activeEnabled, totalActivated);
        items.add(UItem.asButton(ID_ACCOUNT_MANAGER, R.drawable.settings_account, getString(R.string.CherryGramAccountManager), accountSummary));
        items.add(UItem.asShadow(getString(R.string.CherryGramAccountManagerInfo)));

        // Privacy
        items.add(UItem.asHeader(getString(R.string.CherryGramPrivacy)));
        items.add(UItem.asButtonCheck(ID_GHOST_MODE, getString(R.string.CherryGramGhostMode), getString(R.string.CherryGramGhostModeInfo))
                .setChecked(GhostModeController.getInstance(currentAccount).isEnabled()));
        if (GhostModeController.getInstance(currentAccount).isEnabled()) {
            items.add(UItem.asButtonCheck(ID_SEEN_ON_REPLY, getString(R.string.CherryGramSeenOnReply), getString(R.string.CherryGramSeenOnReplyInfo))
                    .setChecked(GhostModeController.getInstance(currentAccount).isSeenOnReplyEnabled()));
        }
        items.add(UItem.asShadow(null));

        // Chats & Messages
        items.add(UItem.asHeader(getString(R.string.CherryGramChatsMessages)));
        items.add(UItem.asButtonCheck(ID_KEEP_DELETED, getString(R.string.CherryGramKeepDeletedMessages), getString(R.string.CherryGramKeepDeletedMessagesInfo))
                .setChecked(DeletedMessagesArchive.getInstance(currentAccount).isEnabled()));
        items.add(UItem.asButton(ID_CLEAR_DELETED, getString(R.string.CherryGramClearDeletedMessages), null).red());
        items.add(UItem.asShadow(getString(R.string.CherryGramClearDeletedMessagesInfo)));

        // Calls & Voice
        items.add(UItem.asHeader(getString(R.string.CherryGramCallsVoice)));
        items.add(UItem.asButtonCheck(ID_NO_MIC_BLINK, getString(R.string.CherryGramNoMicBlink), getString(R.string.CherryGramNoMicBlinkInfo))
                .setChecked(SharedConfig.isNoMicBlink()));
        items.add(UItem.asButtonCheck(ID_SELECTED_AUDIO, getString(R.string.CherryGramSelectedAudio), getString(R.string.CherryGramSelectedAudioInfo))
                .setChecked(ModConfig.isUseDeviceAudio()));
        items.add(UItem.asButton(ID_VOICE_EFFECTS, getString(R.string.CherryGramVoiceEffects), getVoiceEffectName()));
        items.add(UItem.asShadow(getString(R.string.CherryGramVoiceEffectsInfo)));

        // Official Bots
        items.add(UItem.asHeader(getString(R.string.CherryGramOfficialBots)));
        items.add(SettingsActivity.SettingCell.Factory.of(ID_BOT_MANAGEMENT, IconBackgroundColors.PURPLE.top, IconBackgroundColors.PURPLE.bottom, R.drawable.settings_features, getString(R.string.CherryGramBotManagement), "@CherryMNGbot"));
        items.add(SettingsActivity.SettingCell.Factory.of(ID_BOT_CHERRY_MUSIC, IconBackgroundColors.RED.top, IconBackgroundColors.RED.bottom, R.drawable.settings_sounds, getString(R.string.CherryGramBotCherryMusic), "@Cherry_RedioBot"));
        items.add(SettingsActivity.SettingCell.Factory.of(ID_BOT_COFFEE_MUSIC, IconBackgroundColors.ORANGE.top, IconBackgroundColors.ORANGE.bottom, R.drawable.settings_gift, getString(R.string.CherryGramBotCoffeeMusic), "@TGCoffee_Musicbot"));
        items.add(UItem.asShadow(null));

        // About CherryGram (centered logo + version)
        items.add(UItem.asHeader(getString(R.string.CherryGramAbout)));
        items.add(UItem.asCustom(aboutHeaderView));
        items.add(UItem.asShadow(null));

        // Our channels
        items.add(UItem.asHeader(getString(R.string.CherryGramOurChannels)));
        items.add(SettingsActivity.SettingCell.Factory.of(ID_CHANNEL_UPDATES, IconBackgroundColors.BLUE.top, IconBackgroundColors.BLUE.bottom, R.drawable.settings_channel, getString(R.string.CherryGramUpdatesChannelTitle), "@Alfabots_update"));
        items.add(SettingsActivity.SettingCell.Factory.of(ID_CHANNEL_SUPPORT, IconBackgroundColors.PURPLE.top, IconBackgroundColors.PURPLE.bottom, R.drawable.settings_group, getString(R.string.CherryGramSupportChannel), "@Alfabots_support"));
        items.add(UItem.asShadow(null));

        // Support (Owners)
        items.add(UItem.asHeader(getString(R.string.CherryGramSupports)));
        items.add(SettingsActivity.SettingCell.Factory.of(ID_OWNER_1, IconBackgroundColors.GREEN.top, IconBackgroundColors.GREEN.bottom, R.drawable.settings_account, getString(R.string.CherryGramCreatedBy), getString(R.string.CherryGramCreatorValue)));
        items.add(SettingsActivity.SettingCell.Factory.of(ID_OWNER_2, IconBackgroundColors.RED.top, IconBackgroundColors.RED.bottom, R.drawable.settings_account, getString(R.string.CherryGramCoOwner), getString(R.string.CherryGramCoOwnerValue)));
        items.add(UItem.asShadow(null));

        // Company: Cherry Bot (Website, Privacy Policy, Email)
        items.add(UItem.asHeader(getString(R.string.CherryGramCompany)));
        items.add(UItem.asCustom(companyHeaderView));
        items.add(SettingsActivity.SettingCell.Factory.of(ID_WEBSITE, IconBackgroundColors.BLUE_DEEP.top, IconBackgroundColors.BLUE_DEEP.bottom, R.drawable.menu_website, getString(R.string.CherryGramWebsite), "inlinetechbot.github.io/CherryGram"));
        items.add(SettingsActivity.SettingCell.Factory.of(ID_PRIVACY_POLICY, IconBackgroundColors.GREEN.top, IconBackgroundColors.GREEN.bottom, R.drawable.settings_policy, getString(R.string.CherryGramPrivacyPolicy), "github.com/inlinetechbot/CherryGram"));
        items.add(SettingsActivity.SettingCell.Factory.of(ID_EMAIL, IconBackgroundColors.ORANGE_DEEP.top, IconBackgroundColors.ORANGE_DEEP.bottom, R.drawable.settings_ask, getString(R.string.CherryGramEmail), SUPPORT_EMAIL));
        items.add(UItem.asShadow(null));
    }

    private void onClick(UItem item, View view, int position, float x, float y) {
        if (item.id == ID_THEME) {
            showThemeSelector();
        } else if (item.id == ID_ACCOUNT_MANAGER) {
            presentFragment(new CherryGramAccountsActivity());
        } else if (item.id == ID_GHOST_MODE) {
            GhostModeController controller = GhostModeController.getInstance(currentAccount);
            controller.setEnabled(!controller.isEnabled());
            listView.adapter.update(true);
        } else if (item.id == ID_SEEN_ON_REPLY) {
            GhostModeController controller = GhostModeController.getInstance(currentAccount);
            controller.setSeenOnReplyEnabled(!controller.isSeenOnReplyEnabled());
            listView.adapter.update(true);
        } else if (item.id == ID_NO_MIC_BLINK) {
            SharedConfig.setNoMicBlink(!SharedConfig.isNoMicBlink());
            listView.adapter.update(true);
        } else if (item.id == ID_SELECTED_AUDIO) {
            ModConfig.setUseDeviceAudio(!ModConfig.isUseDeviceAudio());
            listView.adapter.update(true);
        } else if (item.id == ID_KEEP_DELETED) {
            DeletedMessagesArchive archive = DeletedMessagesArchive.getInstance(currentAccount);
            archive.setEnabled(!archive.isEnabled());
            listView.adapter.update(true);
        } else if (item.id == ID_CLEAR_DELETED) {
            new AlertDialog.Builder(getContext(), resourceProvider)
                    .setTitle(getString(R.string.CherryGramClearDeletedMessages))
                    .setMessage(getString(R.string.CherryGramClearDeletedMessagesConfirm))
                    .setNegativeButton(getString(R.string.CancelRound), null)
                    .setPositiveButton(getString(R.string.CacheClear), (dialog, which) ->
                            DeletedMessagesArchive.getInstance(currentAccount).clearAll(() -> listView.adapter.update(true)))
                    .show();
        } else if (item.id == ID_VOICE_EFFECTS) {
            showVoiceEffectSelector();
        } else if (item.id == ID_BOT_MANAGEMENT) {
            MessagesController.getInstance(currentAccount).openByUserName("CherryMNGbot", this, 0);
        } else if (item.id == ID_BOT_CHERRY_MUSIC) {
            MessagesController.getInstance(currentAccount).openByUserName("Cherry_RedioBot", this, 0);
        } else if (item.id == ID_BOT_COFFEE_MUSIC) {
            MessagesController.getInstance(currentAccount).openByUserName("TGCoffee_Musicbot", this, 0);
        } else if (item.id == ID_CHANNEL_UPDATES) {
            MessagesController.getInstance(currentAccount).openByUserName("Alfabots_update", this, 1);
        } else if (item.id == ID_CHANNEL_SUPPORT) {
            MessagesController.getInstance(currentAccount).openByUserName("Alfabots_support", this, 1);
        } else if (item.id == ID_OWNER_1) {
            MessagesController.getInstance(currentAccount).openByUserName("unxsaid", this, 0);
        } else if (item.id == ID_OWNER_2) {
            MessagesController.getInstance(currentAccount).openByUserName("ll_cherruu", this, 0);
        } else if (item.id == ID_WEBSITE) {
            Browser.openUrl(getContext(), WEBSITE_URL);
        } else if (item.id == ID_PRIVACY_POLICY) {
            Browser.openUrl(getContext(), PRIVACY_URL);
        } else if (item.id == ID_EMAIL) {
            openSupportEmail();
        }
    }

    private void openSupportEmail() {
        Context context = getContext();
        if (context == null) {
            return;
        }
        try {
            Intent intent = new Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:" + SUPPORT_EMAIL));
            intent.putExtra(Intent.EXTRA_SUBJECT, "CherryGram Support");
            context.startActivity(intent);
        } catch (Exception e) {
            try {
                android.content.ClipboardManager clipboard = (android.content.ClipboardManager) context.getSystemService(Context.CLIPBOARD_SERVICE);
                if (clipboard != null) {
                    clipboard.setPrimaryClip(android.content.ClipData.newPlainText("email", SUPPORT_EMAIL));
                }
                Toast.makeText(context, SUPPORT_EMAIL + " (" + LocaleController.getString(R.string.TextCopied) + ")", Toast.LENGTH_SHORT).show();
            } catch (Exception ignore) {
            }
        }
    }

    private void showThemeSelector() {
        CharSequence[] themes = new CharSequence[] {
                getString(R.string.CherryGramThemeDefault),
                getString(R.string.CherryGramThemeRed),
                getString(R.string.CherryGramThemeMidnight),
                getString(R.string.CherryGramThemeRoseLight)
        };
        int selected = ModConfig.getCherryTheme();
        CharSequence[] displayed = themes.clone();
        displayed[selected] = "\u2713 " + displayed[selected];
        new AlertDialog.Builder(getContext(), resourceProvider)
                .setTitle(getString(R.string.CherryGramTheme))
                .setItems(displayed, (dialog, which) -> applyCherryTheme(which))
                .show();
    }

    private void applyCherryTheme(int preset) {
        ModConfig.setCherryTheme(preset);
        Theme.ThemeInfo target;
        int accentId;
        switch (preset) {
            case ModConfig.CHERRY_THEME_RED:
                target = Theme.getTheme("Blue");
                accentId = 6;
                break;
            case ModConfig.CHERRY_THEME_MIDNIGHT:
                target = Theme.getTheme("Night");
                accentId = 6;
                break;
            case ModConfig.CHERRY_THEME_ROSE_LIGHT:
                target = Theme.getTheme("Day");
                accentId = 10;
                break;
            default:
                target = Theme.getTheme("Blue");
                accentId = Theme.DEFALT_THEME_ACCENT_ID;
                break;
        }
        if (target != null) {
            target.currentAccentId = accentId;
            Theme.turnOffAutoNight(this);
            Theme.applyTheme(target, false);
            EmojiThemes.saveCustomTheme(target, accentId);
            if (parentLayout != null) {
                parentLayout.rebuildAllFragmentViews(true, true);
            }
        }
        updateCustomViewColors();
        if (listView != null) {
            listView.adapter.update(true);
        }
    }

    private void updateCustomViewColors() {
        if (aboutTitleView != null) {
            aboutTitleView.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteBlackText, resourceProvider));
        }
        if (aboutVersionView != null) {
            aboutVersionView.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteGrayText2, resourceProvider));
        }
        if (companyHeaderView != null) {
            companyHeaderView.setBackgroundColor(Theme.getColor(Theme.key_windowBackgroundWhite, resourceProvider));
        }
        if (companyTitleView != null) {
            companyTitleView.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteBlackText, resourceProvider));
        }
        if (companyDescView != null) {
            companyDescView.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteGrayText, resourceProvider));
        }
    }

    private String getCherryThemeName() {
        switch (ModConfig.getCherryTheme()) {
            case ModConfig.CHERRY_THEME_RED:
                return getString(R.string.CherryGramThemeRed);
            case ModConfig.CHERRY_THEME_MIDNIGHT:
                return getString(R.string.CherryGramThemeMidnight);
            case ModConfig.CHERRY_THEME_ROSE_LIGHT:
                return getString(R.string.CherryGramThemeRoseLight);
            default:
                return getString(R.string.CherryGramThemeDefault);
        }
    }

    private void showVoiceEffectSelector() {
        CharSequence[] effects = new CharSequence[] {
                getString(R.string.CherryGramVoiceEffectNormal),
                getString(R.string.CherryGramVoiceEffectChild),
                getString(R.string.CherryGramVoiceEffectAdult),
                getString(R.string.CherryGramVoiceEffectRobot),
                getString(R.string.CherryGramVoiceEffectEcho),
                getString(R.string.CherryGramVoiceEffectFemale)
        };
        int selected = ModConfig.getCurrentVoiceEffect();
        CharSequence[] displayedEffects = effects.clone();
        displayedEffects[selected] = "\u2713 " + displayedEffects[selected];
        new AlertDialog.Builder(getContext(), resourceProvider)
                .setTitle(getString(R.string.CherryGramVoiceEffects))
                .setItems(displayedEffects, (dialog, which) -> {
                    ModConfig.setCurrentVoiceEffect(which);
                    listView.adapter.update(true);
                })
                .show();
    }

    private String getVoiceEffectName() {
        switch (ModConfig.getCurrentVoiceEffect()) {
            case ModConfig.VOICE_EFFECT_CHILD:
                return getString(R.string.CherryGramVoiceEffectChild);
            case ModConfig.VOICE_EFFECT_ADULT:
                return getString(R.string.CherryGramVoiceEffectAdult);
            case ModConfig.VOICE_EFFECT_ROBOT:
                return getString(R.string.CherryGramVoiceEffectRobot);
            case ModConfig.VOICE_EFFECT_ECHO:
                return getString(R.string.CherryGramVoiceEffectEcho);
            case ModConfig.VOICE_EFFECT_FEMALE:
                return getString(R.string.CherryGramVoiceEffectFemale);
            default:
                return getString(R.string.CherryGramVoiceEffectNormal);
        }
    }

    private boolean onLongClick(UItem item, View view, int position, float x, float y) {
        return false;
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
            updateCustomViewColors();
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
