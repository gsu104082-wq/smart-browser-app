package com.smartbrowser.app;

import android.annotation.SuppressLint;
import android.app.DownloadManager;
import android.content.Context;
import android.content.SharedPreferences;
import android.net.Uri;
import android.os.Bundle;
import android.os.Environment;
import android.view.View;
import android.webkit.*;
import android.widget.*;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.app.AppCompatDelegate;
import java.util.*;

public class Main extends AppCompatActivity {

    private WebView webView;
    private EditText urlBar;
    private LinearLayout container;
    private FrameLayout videoContainer;
    private VideoView videoView;
    private ImageButton btnCloseVideo;
    private boolean isVideoPlaying = false;
    private boolean incognito = false;
    private boolean dataSaver = false;
    private boolean darkMode = false;

    private static final String[] AD_PATTERNS = {
        "doubleclick", "googlesyndication", "adnetwork", "adsystem",
        "popads", "popcash", "adsterra", "propeller", "taboola",
        "outbrain", "mgid", "revcontent", "adblade", "content.ad",
        "ads.google", "adserver", "adtech", "clicksor"
    };

    private static final String[] VIDEO_PATTERNS = {
        ".mp4", ".webm", ".ogg", ".m3u8", "youtube.com/watch",
        "youtu.be/", "facebook.com/watch", "vimeo.com", "dailymotion.com"
    };

    @SuppressLint("SetJavaScriptEnabled")
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        loadPrefs();
        applyTheme();

        webView = findViewById(R.id.webView);
        urlBar = findViewById(R.id.urlBar);
        videoContainer = findViewById(R.id.videoContainer);
        videoView = findViewById(R.id.videoView);
        btnCloseVideo = findViewById(R.id.closeVideo);

        WebSettings ws = webView.getSettings();
        ws.setJavaScriptEnabled(true);
        ws.setDomStorageEnabled(true);
        ws.setLoadWithOverviewMode(true);
        ws.setUseWideViewPort(true);
        ws.setMediaPlaybackRequiresUserGesture(false);
        ws.setCacheMode(WebSettings.LOAD_DEFAULT);

        if (dataSaver) ws.setBlockNetworkImage(true);

        webView.setWebViewClient(new CustomWebViewClient());
        webView.setWebChromeClient(new WebChromeClient() {
            @Override
            public void onProgressChanged(WebView view, int newProgress) {
                super.onProgressChanged(view, newProgress);
            }
        });

        webView.loadUrl("https://www.google.com");

        urlBar.setOnEditorActionListener((v, actionId, event) -> {
            String text = urlBar.getText().toString().trim();
            if (!text.isEmpty()) {
                if (!text.startsWith("http")) text = "https://" + text;
                webView.loadUrl(text);
            }
            return true;
        });

        btnCloseVideo.setOnClickListener(v -> stopVideo());

        findViewById(R.id.btnBack).setOnClickListener(v -> {
            if (webView.canGoBack()) webView.goBack();
        });
        findViewById(R.id.btnForward).setOnClickListener(v -> {
            if (webView.canGoForward()) webView.goForward();
        });
        findViewById(R.id.btnRefresh).setOnClickListener(v -> webView.reload());
        findViewById(R.id.btnTabs).setOnClickListener(v -> showTabs());
        findViewById(R.id.btnMore).setOnClickListener(v -> showMore());
    }

    private void loadPrefs() {
        SharedPreferences p = getSharedPreferences("browser", MODE_PRIVATE);
        incognito = p.getBoolean("incognito", false);
        dataSaver = p.getBoolean("dataSaver", false);
        darkMode = p.getBoolean("darkMode", false);
    }

    private void applyTheme() {
        if (darkMode) AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_YES);
        else AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO);
    }

    private class CustomWebViewClient extends WebViewClient {
        @Override
        public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
            String url = request.getUrl().toString();
            return handleUrl(url);
        }

        @Override
        public boolean shouldOverrideUrlLoading(WebView view, String url) {
            return handleUrl(url);
        }
    }

    private boolean handleUrl(String url) {
        if (isAd(url)) return true;
        if (isVideo(url) && !isVideoPlaying) {
            playVideo(url);
            return true;
        }
        return false;
    }

    private boolean isAd(String url) {
        String l = url.toLowerCase(Locale.ROOT);
        for (String p : AD_PATTERNS) if (l.contains(p)) return true;
        return false;
    }

    private boolean isVideo(String url) {
        String l = url.toLowerCase(Locale.ROOT);
        for (String p : VIDEO_PATTERNS) if (l.contains(p)) return true;
        return false;
    }

    private void playVideo(String url) {
        isVideoPlaying = true;
        webView.setVisibility(View.GONE);
        videoContainer.setVisibility(View.VISIBLE);
        videoView.setVideoURI(Uri.parse(url));
        videoView.requestFocus();
        videoView.start();

        videoView.setOnCompletionListener(mp -> stopVideo());
    }

    private void stopVideo() {
        isVideoPlaying = false;
        videoContainer.setVisibility(View.GONE);
        webView.setVisibility(View.VISIBLE);
        videoView.stopPlayback();
    }

    private void showTabs() {
        Toast.makeText(this, "العلامات: قيد التطوير", Toast.LENGTH_SHORT).show();
    }

    private void showMore() {
        String[] items = {
            "وضع التصفح المتخفي",
            "توفير البيانات",
            "الوضع الليلي",
            "سجل التصفح",
            "المفضلة",
            "إدارة التنزيلات",
            "القارئ",
            "ترجمة الصفحة",
            "حظر لقطات الشاشة",
            "تصدير المفضلة"
        };
        new android.app.AlertDialog.Builder(this)
            .setTitle("المزيد")
            .setItems(items, (dialog, which) -> handleMore(which))
            .show();
    }

    private void handleMore(int which) {
        SharedPreferences.Editor e = getSharedPreferences("browser", MODE_PRIVATE).edit();
        switch (which) {
            case 0: incognito = !incognito; e.putBoolean("incognito", incognito); break;
            case 1: dataSaver = !dataSaver; e.putBoolean("dataSaver", dataSaver); webView.getSettings().setBlockNetworkImage(dataSaver); break;
            case 2: darkMode = !darkMode; e.putBoolean("darkMode", darkMode); applyTheme(); recreate(); break;
            case 3: Toast.makeText(this, "السجل: قيد التطوير", Toast.LENGTH_SHORT).show(); break;
            case 4: Toast.makeText(this, "المفضلة: قيد التطوير", Toast.LENGTH_SHORT).show(); break;
            case 5: Toast.makeText(this, "التنزيلات: قيد التطوير", Toast.LENGTH_SHORT).show(); break;
            case 6: Toast.makeText(this, "وضع القارئ: قيد التطوير", Toast.LENGTH_SHORT).show(); break;
            case 7: Toast.makeText(this, "الترجمة: قيد التطوير", Toast.LENGTH_SHORT).show(); break;
            case 8: getWindow().setFlags(android.view.WindowManager.LayoutParams.FLAG_SECURE, android.view.WindowManager.LayoutParams.FLAG_SECURE); Toast.makeText(this, "تم حظر لقطات الشاشة", Toast.LENGTH_SHORT).show(); break;
            case 9: Toast.makeText(this, "تصدير المفضلة: قيد التطوير", Toast.LENGTH_SHORT).show(); break;
        }
        e.apply();
    }

    @Override
    public void onBackPressed() {
        if (isVideoPlaying) { stopVideo(); return; }
        if (webView.canGoBack()) webView.goBack();
        else super.onBackPressed();
    }
}
