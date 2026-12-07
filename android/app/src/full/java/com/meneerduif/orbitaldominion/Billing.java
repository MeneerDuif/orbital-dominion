package com.meneerduif.orbitaldominion;

import android.app.Activity;
import android.webkit.WebView;

/** Developer build: no Google Play billing, so the game unlocks everything. */
final class Billing {
    private Billing() {}
    static void attach(Activity activity, WebView web) {}
}
