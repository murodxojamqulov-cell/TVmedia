package com.example.tvmedia;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.text.InputType;
import android.view.KeyEvent;
import android.view.ViewGroup;
import android.webkit.JavascriptInterface;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceError;
import android.webkit.WebResourceRequest;
import android.webkit.WebResourceResponse;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.EditText;

public class MainActivity extends Activity {

    private static final String DEFAULT_ADDRESS = "http://192.168.137.1:8080/?key=1234";

    private WebView webView;
    private SharedPreferences prefs;
    private AlertDialog dialog;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        prefs = getSharedPreferences("tv", MODE_PRIVATE);

        webView = new WebView(this);
        webView.setLayoutParams(new ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        webView.setBackgroundColor(0xFF1B2430);
        webView.setKeepScreenOn(true);

        WebSettings s = webView.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setMediaPlaybackRequiresUserGesture(false);

        webView.addJavascriptInterface(new Bridge(), "Android");
        webView.setWebChromeClient(new WebChromeClient());
        webView.setWebViewClient(new WebViewClient() {
            @Override
            public void onReceivedError(WebView v, WebResourceRequest r, WebResourceError e) {
                if (r.isForMainFrame()) {
                    showAddressDialog("Ulanib bo'lmadi. Manzilni tekshiring:");
                }
            }

            @Override
            public void onReceivedHttpError(WebView v, WebResourceRequest r, WebResourceResponse resp) {
                if (r.isForMainFrame() && resp.getStatusCode() == 403) {
                    showAddressDialog("Parol noto'g'ri. Manzilni (?key=...) tekshiring:");
                }
            }
        });

        setContentView(webView);

        String saved = prefs.getString("address", null);
        if (saved == null) {
            showAddressDialog("Kompyuter manzilini kiriting:");
        } else {
            webView.loadUrl(saved);
        }
    }

    /** Dastur (sahifa) ichidagi "Manzil" tugmasi shuni chaqiradi. */
    private class Bridge {
        @JavascriptInterface
        public void changeAddress() {
            runOnUiThread(() -> showAddressDialog("Yangi manzilni kiriting:"));
        }
    }

    private void showAddressDialog(String message) {
        if (dialog != null && dialog.isShowing()) return;

        final EditText input = new EditText(this);
        input.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_URI);
        input.setSingleLine(true);
        input.setText(prefs.getString("address", DEFAULT_ADDRESS));
        input.setSelection(input.getText().length());

        dialog = new AlertDialog.Builder(this)
                .setTitle(message)
                .setView(input)
                .setPositiveButton("Saqlash", (d, w) -> {
                    String url = input.getText().toString().trim();
                    if (url.isEmpty()) return;
                    if (!url.startsWith("http://") && !url.startsWith("https://")) {
                        url = "http://" + url;
                    }
                    prefs.edit().putString("address", url).apply();
                    webView.loadUrl(url);
                })
                .setNegativeButton("Bekor qilish", null)
                .show();
    }

    @Override
    public boolean onKeyDown(int keyCode, KeyEvent event) {
        if (keyCode == KeyEvent.KEYCODE_MENU) {
            showAddressDialog("Manzilni o'zgartirish:");
            return true;
        }
        return super.onKeyDown(keyCode, event);
    }

    /** "Orqaga" tugmasi: avval video/rasm oynasini yopadi, bo'lmasa ilovadan chiqadi. */
    @Override
    public void onBackPressed() {
        webView.evaluateJavascript(
                "(window.closeViewer && window.closeViewer()) ? '1' : '0'",
                result -> {
                    if (!"\"1\"".equals(result)) {
                        finish();
                    }
                });
    }

    @Override
    protected void onDestroy() {
        if (webView != null) webView.destroy();
        super.onDestroy();
    }
}
