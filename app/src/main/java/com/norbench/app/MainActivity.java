package com.norbench.app;

import android.app.Activity;
import android.content.Intent;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowManager;
import android.webkit.ValueCallback;
import android.webkit.WebResourceRequest;
import android.webkit.WebChromeClient;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.ProgressBar;
import android.widget.TextView;

/** Vỏ mỏng: WebView tải giao diện nor-Bench trong assets, có màn hình chào và cầu nối NorNative. */
public class MainActivity extends Activity {

    private static final int REQ_FILE = 7;
    private static final int BG = Color.parseColor("#060814");
    private static final int ACCENT = Color.parseColor("#38A8FF");   // màu vòng xoay (xanh của logo)
    private static final int TAG_COLOR = Color.parseColor("#8FA3C0");
    private static final long MIN_SPLASH_MS = 1200;                    // thời gian chào tối thiểu
    private static final long MAX_SPLASH_MS = 6000;                    // quá lâu thì vẫn vào app

    private final Handler ui = new Handler(Looper.getMainLooper());
    private FrameLayout root;
    private WebView web;
    private View splash;
    private ValueCallback<Uri[]> fileCb;
    private boolean pageReady = false;
    private boolean splashGone = false;
    private long splashStart;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        WebView.setWebContentsDebuggingEnabled(false);

        root = new FrameLayout(this);
        root.setBackgroundColor(BG);

        web = new WebView(this);
        web.setBackgroundColor(BG);
        web.setFilterTouchesWhenObscured(true);
        root.addView(web, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        splash = buildSplash();
        root.addView(splash, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        setContentView(root);
        splashStart = SystemClock.uptimeMillis();

        WebSettings s = web.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setAllowFileAccess(true);                       // cần để đọc giao diện trong assets
        s.setAllowFileAccessFromFileURLs(false);
        s.setAllowUniversalAccessFromFileURLs(false);
        s.setAllowContentAccess(false);
        s.setMixedContentMode(WebSettings.MIXED_CONTENT_NEVER_ALLOW);
        s.setSaveFormData(false);
        s.setGeolocationEnabled(false);
        s.setMediaPlaybackRequiresUserGesture(false);
        s.setTextZoom(100);

        web.addJavascriptInterface(new NorBridge(this), "NorNative");
        web.setWebViewClient(new WebViewClient() {
            /** Chỉ cho mở giao diện trong assets; mọi điều hướng ra ngoài đều bị chặn. */
            @Override
            public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
                String u = request.getUrl().toString();
                return !(u.startsWith("file:///android_asset/") || u.startsWith("about:blank"));
            }

            @Override
            public void onPageFinished(WebView view, String url) {
                pageReady = true;
                hideSplash();
            }
        });
        web.setWebChromeClient(new WebChromeClient() {
            @Override
            public boolean onShowFileChooser(WebView view, ValueCallback<Uri[]> cb, FileChooserParams params) {
                if (fileCb != null) fileCb.onReceiveValue(null);
                fileCb = cb;
                try {
                    startActivityForResult(params.createIntent(), REQ_FILE);
                } catch (Exception e) {
                    fileCb = null;
                    return false;
                }
                return true;
            }
        });

        // Chốt chặn: dù trang chậm thế nào cũng không kẹt ở màn hình chào.
        ui.postDelayed(new Runnable() {
            @Override
            public void run() {
                pageReady = true;
                hideSplash();
            }
        }, MAX_SPLASH_MS);

        try {
            String html = AssetCrypto.loadHtml(this);
            web.loadDataWithBaseURL("file:///android_asset/", html, "text/html", "utf-8", null);
        } catch (Throwable t) {
            web.loadData("<html><body style='background:#000;color:#f66;font-family:sans-serif;padding:24px'>"
                + "Khong doc duoc giao dien (ui.bin loi hoac thieu). Gui log nay cho Claude: "
                + android.text.TextUtils.htmlEncode(String.valueOf(t)) + "</body></html>", "text/html", "utf-8");
        }
    }

    private int dp(float v) {
        return Math.round(TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, v, getResources().getDisplayMetrics()));
    }

    /** Màn hình chào: hình minh họa ở trên, vòng xoay, logo chữ và bản quyền ở dưới. */
    private View buildSplash() {
        FrameLayout f = new FrameLayout(this);
        f.setBackgroundColor(BG);
        f.setClickable(true);

        int sw = getResources().getDisplayMetrics().widthPixels;
        int sh = getResources().getDisplayMetrics().heightPixels;

        final SplashArt art = new SplashArt(this);
        FrameLayout.LayoutParams ap = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, Math.round(sh * 0.60f));
        ap.gravity = Gravity.TOP;
        ap.topMargin = Math.round(sh * 0.10f);
        f.addView(art, ap);

        final ProgressBar pb = new ProgressBar(this, null, android.R.attr.progressBarStyleSmall);
        pb.setIndeterminate(true);
        pb.setIndeterminateTintList(ColorStateList.valueOf(ACCENT));
        FrameLayout.LayoutParams pp = new FrameLayout.LayoutParams(dp(26), dp(26));
        pp.gravity = Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL;
        pp.bottomMargin = dp(132);
        f.addView(pb, pp);

        final ImageView word = new ImageView(this);
        word.setImageResource(R.drawable.splash_wordmark);
        word.setAdjustViewBounds(true);
        FrameLayout.LayoutParams wp = new FrameLayout.LayoutParams(
                Math.round(sw * 0.50f), ViewGroup.LayoutParams.WRAP_CONTENT);
        wp.gravity = Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL;
        wp.bottomMargin = dp(66);
        f.addView(word, wp);

        final TextView copy = new TextView(this);
        copy.setText(R.string.splash_copyright);
        copy.setTextColor(TAG_COLOR);
        copy.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11);
        copy.setLetterSpacing(0.04f);
        copy.setGravity(Gravity.CENTER);
        FrameLayout.LayoutParams cp = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        cp.gravity = Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL;
        cp.bottomMargin = dp(26);
        f.addView(copy, cp);

        // Hoạt ảnh vào: hình minh họa hiện trước, rồi logo, bản quyền và vòng xoay.
        art.setAlpha(0f);
        word.setAlpha(0f);
        copy.setAlpha(0f);
        pb.setAlpha(0f);
        art.animate().alpha(1f).setDuration(450).start();
        word.animate().alpha(1f).setStartDelay(250).setDuration(450).start();
        copy.animate().alpha(1f).setStartDelay(450).setDuration(400).start();
        pb.animate().alpha(1f).setStartDelay(450).setDuration(400).start();
        return f;
    }

    /** Ẩn màn hình chào: chờ đủ thời gian tối thiểu rồi mờ dần để lộ app. */
    private void hideSplash() {
        if (splashGone || !pageReady || splash == null) return;
        splashGone = true;
        long wait = Math.max(0L, MIN_SPLASH_MS - (SystemClock.uptimeMillis() - splashStart));
        ui.postDelayed(new Runnable() {
            @Override
            public void run() {
                splash.animate().alpha(0f).setDuration(350).withEndAction(new Runnable() {
                    @Override
                    public void run() {
                        root.removeView(splash);
                        splash = null;
                    }
                }).start();
            }
        }, wait);
    }

    /** Nút Back: để giao diện đóng cửa sổ, trang LAB trước; hết việc đó mới thoát app. */
    @Override
    public void onBackPressed() {
        web.evaluateJavascript("(function(){try{return window.nbBack?nbBack():false;}catch(e){return false;}})()",
                new ValueCallback<String>() {
                    @Override
                    public void onReceiveValue(String v) {
                        if (!"true".equals(v)) MainActivity.super.onBackPressed();
                    }
                });
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        if (requestCode == REQ_FILE) {
            if (fileCb != null) {
                fileCb.onReceiveValue(WebChromeClient.FileChooserParams.parseResult(resultCode, data));
                fileCb = null;
            }
            return;
        }
        super.onActivityResult(requestCode, resultCode, data);
    }
}
