package org.telegram.messenger;

import java.net.URL;

public final class UpdateTrustTest {
    public static void main(String[] args) throws Exception {
        String releases = "https://github.com/inlinetechbot/CherryGram/releases/";
        String tag = releases + "tag/v13.3.1";
        String apk = releases + "download/v13.3.1/CherryGram-v13.3.1.apk";
        String hash = "a".repeat(64);
        check(CherryGramUpdateTrust.isRelease("13.3.1", tag, apk, hash));
        check(!CherryGramUpdateTrust.isRelease("13.3.1", tag, apk + "?x=1", hash));
        check(!CherryGramUpdateTrust.isRelease("13.3.1", tag, apk.replace("CherryGram/", "Other/"), hash));
        check(!CherryGramUpdateTrust.isRelease("13.3.1", tag, apk, hash.substring(1)));
        check(!CherryGramUpdateTrust.isRelease("13.3.1-beta", tag, apk, hash));
        check(CherryGramUpdateTrust.isTransport(new URL(apk), true));
        check(CherryGramUpdateTrust.isTransport(new URL("https://release-assets.githubusercontent.com/path?token=fixture"), false));
        for (String url : new String[] {
                "http://release-assets.githubusercontent.com/apk",
                "https://release-assets.githubusercontent.com.evil.example/apk",
                "https://user@release-assets.githubusercontent.com/apk",
                "https://release-assets.githubusercontent.com:8443/apk",
                "https://github.com/unrelated/other",
        }) check(!CherryGramUpdateTrust.isTransport(new URL(url), false));
        System.out.println("12 update source and manifest checks passed.");
    }

    private static void check(boolean result) {
        if (!result) throw new AssertionError("Update trust decision differed from expectation");
    }
}
