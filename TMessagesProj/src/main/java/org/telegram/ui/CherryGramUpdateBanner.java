package org.telegram.ui;

import static org.telegram.messenger.AndroidUtilities.dp;
import static org.telegram.messenger.LocaleController.getString;

import android.content.Context;
import android.text.TextUtils;
import android.view.Gravity;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

import org.telegram.messenger.CherryGramUpdateChecker;
import org.telegram.messenger.CherryGramUpdateDownload;
import org.telegram.messenger.LocaleController;
import org.telegram.messenger.R;
import org.telegram.ui.ActionBar.Theme;

final class CherryGramUpdateBanner extends LinearLayout {
    private final TextView status;
    private final Button secondary;
    private final Button primary;

    CherryGramUpdateBanner(Context context) {
        super(context);
        setOrientation(HORIZONTAL);
        setGravity(Gravity.CENTER_VERTICAL);
        status = new TextView(context);
        status.setTextSize(13);
        status.setPaddingRelative(dp(12), 0, dp(4), 0);
        status.setMaxLines(2);
        status.setEllipsize(TextUtils.TruncateAt.END);
        addView(status, new LayoutParams(0, LayoutParams.WRAP_CONTENT, 1));
        secondary = addAction(context);
        primary = addAction(context);
        setVisibility(GONE);
    }

    private Button addAction(Context context) {
        Button button = new Button(context, null, android.R.attr.borderlessButtonStyle);
        button.setAllCaps(false);
        button.setTextSize(13);
        button.setMinimumWidth(dp(48));
        button.setMinWidth(dp(48));
        button.setPaddingRelative(dp(8), 0, dp(8), 0);
        addView(button, new LayoutParams(LayoutParams.WRAP_CONTENT, dp(48)));
        return button;
    }

    void refresh(LaunchActivity activity) {
        if (activity == null || !activity.canShowCherryGramUpdate()) {
            setVisibility(GONE);
            return;
        }
        CherryGramUpdateChecker.Release release = CherryGramUpdateChecker.getPromptableRelease(getContext());
        CherryGramUpdateDownload.Transfer job = CherryGramUpdateDownload.current();
        if (job != null && job.running) release = job.release;
        if (release == null) {
            setVisibility(GONE);
            return;
        }
        final CherryGramUpdateChecker.Release shown = release;
        if (job != null && job.release.versionCode != release.versionCode) job = null;
        boolean running = job != null && job.running;
        boolean ready = job != null && job.isReady();
        renderState(shown, job);
        secondary.setOnClickListener(v -> {
            if (running) CherryGramUpdateDownload.cancel();
            else {
                CherryGramUpdateChecker.rememberPrompt(getContext(), shown);
                refresh(activity);
            }
        });
        primary.setOnClickListener(v -> {
            if (!activity.canShowCherryGramUpdate()) return;
            if (ready) CherryGramUpdateDownload.install(activity);
            else CherryGramUpdateDownload.start(getContext(), shown);
        });
    }

    // Shared by the real Chats banner and the debug-only acceptance harness.
    void renderState(CherryGramUpdateChecker.Release shown, CherryGramUpdateDownload.Transfer job) {
        boolean running = job != null && job.running;
        boolean ready = job != null && job.isReady();
        int color = Theme.getColor(Theme.key_featuredStickers_buttonText);
        status.setTextColor(color);
        secondary.setTextColor(color);
        primary.setTextColor(color);
        String title = LocaleController.formatString(R.string.CherryGramUpdateVersion, shown.versionName);
        if (running) {
            status.setText(title + "\n" + (job.progress < 0 ? getString(R.string.CherryGramUpdateDownloading)
                    : LocaleController.formatString(R.string.CherryGramUpdatePercent, job.progress)));
        } else {
            status.setText(job != null && job.error != 0 ? title + "\n" + getString(job.error) : title);
        }
        secondary.setText(running ? R.string.CherryGramUpdateCancel : R.string.CherryGramUpdateLater);
        primary.setVisibility(running ? GONE : VISIBLE);
        primary.setText(ready ? R.string.CherryGramUpdateInstall
                : job != null && job.error != 0 ? R.string.CherryGramUpdateRetry : R.string.CherryGramUpdateNow);
        setVisibility(VISIBLE);
    }
}
