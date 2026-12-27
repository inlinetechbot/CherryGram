package org.telegram.messenger;

import java.net.URL;
import java.util.Locale;

final class CherryGramUpdateTrust {
    static final String PACKAGE = "com.unxsaid.cherrygram";
    // Public fingerprint for the owner-approved 2026 production signer.
    static final String PRODUCTION_CERT_SHA256 = "2bbca92607cac8001d55828cc9cd1be98a0ecf6e472c23183823e3509364c9fd";
    private static final String RELEASES = "https://github.com/inlinetechbot/CherryGram/releases/";

    private CherryGramUpdateTrust() {}

    static boolean isRelease(String version, String releaseUrl, String apkUrl, String hash) {
        if (!version.matches("[0-9]{1,4}\\.[0-9]{1,4}\\.[0-9]{1,4}") || !hash.matches("[a-fA-F0-9]{64}")) return false;
        String tag = "v" + version;
        return (RELEASES + "tag/" + tag).equals(releaseUrl)
                && (RELEASES + "download/" + tag + "/CherryGram-" + tag + ".apk").equals(apkUrl);
    }

    static boolean isTransport(URL url, boolean initial) {
        String host = url.getHost().toLowerCase(Locale.ROOT);
        boolean allowed = initial ? host.equals("github.com")
                : host.equals("release-assets.githubusercontent.com") || host.equals("objects.githubusercontent.com");
        return allowed && "https".equals(url.getProtocol()) && url.getUserInfo() == null
                && url.getRef() == null && (url.getPort() == -1 || url.getPort() == 443);
    }
}
