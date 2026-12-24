package com.kankan.globaltraveling;
// Compile-only declaration. The packaged activity comes from 1.2.
public class MainActivity extends android.app.Activity {
    double currentLat, currentLng;
    String currentName;
    android.webkit.WebView webView;
    android.widget.TextView tvStatus;
    native void chooseFavorite(double lat, double lng, String name);
}
