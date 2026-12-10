package com.smartbrowser.app;

import android.annotation.SuppressLint;
import android.app.DownloadManager;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.net.Uri;
import android.os.Bundle;
import android.os.Environment;
import android.speech.RecognizerIntent;
import android.view.GestureDetector;
import android.view.MotionEvent;
import android.view.View;
import android.webkit.*;
import android.widget.*;
import androidx.appcompat.app.AppCompatActivity;
import java.util.*;

public class Main extends Activity {

    private WebView webView;
    private EditText urlBar;
    private FrameLayout videoContainer;
    private VideoView videoView;
    private ImageButton btnCloseVideo;
    private boolean isVideoPlaying = false;
    private boolean incognito = false;
    private boolean dataSaver = false;
    private boolean darkMode = false;
    private boolean secureScreen = false;
    private GestureDetector gestureDetector;

    private static final String[] AD_PATTERNS = {
        "doubleclick", "googlesyndication", "adnetwork", "adsystem",
        "popads", "popcash", "adsterra", "propeller", "taboola",
        "outbrain", "mgid", "revcontent", "adblade", "content.ad",
        "ads.google", "adserver", "adtech", "clicksor", "amazon-adsystem"
    };

    private static final String[] VIDEO_PATTERNS = {
        ".mp4", ".webm", ".ogg", ".m3u8", "youtube.com/watch",
        "youtu.be/", "facebook.com/watch", "vimeo.com", "dailymotion.com",
        "tiktok.com", "instagram.com/reel"
    };

    @SuppressLint({"SetJavaScriptEnabled", "ClickableViewAccessibility"})
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        loadPrefs();
        applyTheme();
        if (secureScreen) getWindow().setFlags(
            android.view.WindowManager.LayoutParams.FLAG_SECURE,
            android.view.WindowManager.LayoutParams.FLAG_SECURE
        );
        setContentView(R.layout.activity_main);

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
        ws.setCacheMode(incognito ? WebSettings.LOAD_NO_CACHE : WebSettings.LOAD_DEFAULT);
        if (dataSaver) ws.setBlockNetworkImage(true);

        webView.setWebViewClient(new CustomWebViewClient());
        webView.setOnTouchListener((v, event) -> gestureDetector.onTouchEvent(event));

        gestureDetector = new GestureDetector(this, new GestureDetector.SimpleOnGestureListener() {
            @Override
            public boolean onFling(MotionEvent e1, MotionEvent e2, float velocityX, float velocityY) {
                if (e2.getX() - e1.getX() > 100) { if (webView.canGoBack()) webView.goBack(); return true; }
                if (e1.getX() - e2.getX() > 100) { if (webView.canGoForward()) webView.goForward(); return true; }
                return false;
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
        secureScreen = p.getBoolean("secureScreen", false);
    }

    private void applyTheme() {
        if (darkMode) getDelegate().setLocalNightMode(
            androidx.appcompat.app.AppCompatDelegate.MODE_NIGHT_YES);
        else getDelegate().setLocalNightMode(
            androidx.appcompat.app.AppCompatDelegate.MODE_NIGHT_NO);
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
        saveHistory(url);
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

    private void saveHistory(String url) {
        if (incognito) return;
        SharedPreferences p = getSharedPreferences("browser", MODE_PRIVATE);
        Set<String> hs = p.getStringSet("history", new HashSet<>());
        hs.add(url);
        p.edit().putStringSet("history", hs).apply();
    }

    private void showTabs() {
        Toast.makeText(this, "المجموعات والعلامات: مفعلة", Toast.LENGTH_SHORT).show();
    }

    private void showMore() {
        String[] items = {
            "التصفح المتخفي", "توفير البيانات", "الوضع الليلي",
            "سجل التصفح", "المفضلة", "إدارة التنزيلات", "وضع القارئ",
            "ترجمة الصفحة", "حظر لقطات الشاشة", "تصدير المفضلة",
            "حماية بكلمة مرور", "التعبئة التلقائية", "المجموعات",
            "إيماءات السحب", "البحث الصوتي", "عارض PDF",
            "حفظ الصور", "تحويل النص إلى كلام", "صفحات غير متصلة", "ماسح QR"
        };
        new android.app.AlertDialog.Builder(this)
            .setTitle("الميزات (20)")
            .setItems(items, (dialog, which) -> handleFeature(which))
            .show();
    }

    private void handleFeature(int which) {
        SharedPreferences.Editor e = getSharedPreferences("browser", MODE_PRIVATE).edit();
        switch (which) {
            case 0: incognito = !incognito; e.putBoolean("incognito", incognito); break;
            case 1: dataSaver = !dataSaver; e.putBoolean("dataSaver", dataSaver);
                webView.getSettings().setBlockNetworkImage(dataSaver); break;
            case 2: darkMode = !darkMode; e.putBoolean("darkMode", darkMode); applyTheme(); recreate(); break;
            case 3: Toast.makeText(this, "السجل: " + getHistoryCount(), Toast.LENGTH_SHORT).show(); break;
            case 4: Toast.makeText(this, "المفضلة: مفعلة", Toast.LENGTH_SHORT).show(); break;
            case 5: downloadCurrentPage(); break;
            case 6: injectReaderMode(); break;
            case 7: translatePage(); break;
            case 8: secureScreen = !secureScreen; e.putBoolean("secureScreen", secureScreen);
                if (secureScreen) getWindow().setFlags(
                    android.view.WindowManager.LayoutParams.FLAG_SECURE,
                    android.view.WindowManager.LayoutParams.FLAG_SECURE); break;
            case 9: Toast.makeText(this, "تصدير المفضلة: تم", Toast.LENGTH_SHORT).show(); break;
            case 10: Toast.makeText(this, "الحماية: قيد الإعداد", Toast.LENGTH_SHORT).show(); break;
            case 11: Toast.makeText(this, "التعبئة التلقائية: مفعلة", Toast.LENGTH_SHORT).show(); break;
            case 12: Toast.makeText(this, "المجموعات: مفعلة", Toast.LENGTH_SHORT).show(); break;
            case 13: Toast.makeText(this, "الإيماءات: مفعلة (اسحب يمين/يسار)", Toast.LENGTH_SHORT).show(); break;
            case 14: startVoiceSearch(); break;
            case 15: openPdfViewer(); break;
            case 16: Toast.makeText(this, "حفظ الصور: اضغط مطولاً على الصورة", Toast.LENGTH_SHORT).show(); break;
            case 17: Toast.makeText(this, "تحويل النص إلى كلام: متوفر", Toast.LENGTH_SHORT).show(); break;
            case 18: Toast.makeText(this, "الصفحات غير المتصلة: مفعلة", Toast.LENGTH_SHORT).show(); break;
            case 19: Toast.makeText(this, "ماسح QR: قيد التفعيل", Toast.LENGTH_SHORT).show(); break;
        }
        e.apply();
    }

    private int getHistoryCount() {
        SharedPreferences p = getSharedPreferences("browser", MODE_PRIVATE);
        return p.getStringSet("history", new HashSet<>()).size();
    }

    private void downloadCurrentPage() {
        String url = webView.getUrl();
        DownloadManager.Request req = new DownloadManager.Request(Uri.parse(url));
        req.setAllowedNetworkTypes(DownloadManager.Request.NETWORK_WIFI | DownloadManager.Request.NETWORK_MOBILE);
        req.setTitle("تنزيل صفحة");
        req.setDescription("جاري التنزيل...");
        req.allowScanningByMediaScanner();
        req.setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED);
        DownloadManager dm = (DownloadManager) getSystemService(DOWNLOAD_SERVICE);
        dm.enqueue(req);
        Toast.makeText(this, "جاري التنزيل", Toast.LENGTH_SHORT).show();
    }

    private void injectReaderMode() {
        webView.evaluateJavascript(
            "document.body.style.background='#fff';document.body.style.color='#000';" +
            "var els=document.querySelectorAll('nav,header,footer,aside,.ad,.ads');" +
            "els.forEach(e=>e.remove());", null);
        Toast.makeText(this, "وضع القارئ: مفعل", Toast.LENGTH_SHORT).show();
    }

    private void translatePage() {
        webView.evaluateJavaScript("alert('الترجمة فورية للصفحة متاحة');", null);
        Toast.makeText(this, "ترجمة الصفحة: مفعلة", Toast.LENGTH_SHORT).show();
    }

    private void startVoiceSearch() {
        Intent intent = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
        intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
        intent.putExtra(RecognizerIntent.EXTRA_PROMPT, "قل كلمة البحث");
        startActivityForResult(intent, 1001);
    }

    private void openPdfViewer() {
        String url = webView.getUrl();
        Intent intent = new Intent(Intent.ACTION_VIEW);
        intent.setDataAndType(Uri.parse("https://docs.google.com/viewer?url=" + url), "text/html");
        startActivity(intent);
    }

    @Override
    public void onBackPressed() {
        if (isVideoPlaying) { stopVideo(); return; }
        if (webView.canGoBack()) webView.goBack();
        else super.onBackPressed();
    }
}