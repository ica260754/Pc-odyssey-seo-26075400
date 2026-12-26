package com.pcity.dashwall;

import android.app.Presentation;
import android.app.WallpaperManager;
import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.hardware.display.DisplayManager;
import android.hardware.display.VirtualDisplay;
import android.os.Bundle;
import android.service.wallpaper.WallpaperService;
import android.view.Surface;
import android.view.SurfaceHolder;
import android.webkit.WebResourceRequest;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;

/**
 * 업무 대시보드 웹 페이지를 실시간 배경화면으로 띄운다.
 * 배경화면 화면(Surface)에 개인용 가상 디스플레이를 만들고, 그 위에 WebView를 올린다.
 * 접속 주소는 아래 DASH_URL 한 곳뿐이며, 다른 주소로의 이동은 모두 막는다.
 */
public class DashWallpaperService extends WallpaperService {
    static final String DASH_URL = "https://ica260754.github.io/Pc-odyssey-seo-26075400/";
    static final String DASH_HOST = "ica260754.github.io";
    /** 보기 설정 저장소. "tracks" = 접은 화면에서 시계 + 팔로우업만, "all" = 세 페이지 순환 */
    static final String PREFS = "dashwall";
    static final String KEY_VIEW = "view";

    /** 접은 화면(커버)에서만 팔로우업 페이지를 고정하는 스크립트. 펼친 화면과 PC 화면은 그대로 둔다. */
    static String viewScript(String view) {
        return "(function(v){var s=document.getElementById('pcity-view');"
            + "if(v!=='tracks'){if(s)s.remove();return;}"
            + "if(!s){s=document.createElement('style');s.id='pcity-view';(document.head||document.documentElement).appendChild(s);}"
            + "s.textContent='body.cover .page{opacity:0!important;pointer-events:none}"
            + "body.cover .page.p3{opacity:1!important;pointer-events:auto}"
            + "body.cover #dots{display:none!important}"
            // 시계를 키우고 내용을 아래로 내려 하단 여백을 줄인다
            + "body.cover .m{padding:40px 14px 18px!important;gap:12px!important}body.cover .m .clock{padding:0 6px!important}body.cover .m .clock .time{font-size:62px!important}body.cover .m .clock .sub{font-size:16px!important;margin-top:10px!important}body.cover .p3{gap:0!important}body.cover .p3 .tracks{flex:1 1 auto!important;display:flex!important;flex-direction:column!important;justify-content:space-between!important;padding:18px 18px 14px!important}body.cover .p3 .tk{margin-top:10px!important}';"
            + "})('" + ("tracks".equals(view) ? "tracks" : "all") + "')";
    }

    @Override
    public Engine onCreateEngine() {
        return new DashEngine();
    }

    class DashEngine extends Engine implements SharedPreferences.OnSharedPreferenceChangeListener {
        private SharedPreferences prefs;
        private VirtualDisplay display;
        private Presentation presentation;
        private WebView web;

        @Override
        public void onSurfaceChanged(SurfaceHolder holder, int format, int width, int height) {
            super.onSurfaceChanged(holder, format, width, height);
            int dpi = getResources().getDisplayMetrics().densityDpi;
            Surface surface = holder.getSurface();
            if (display == null) {
                prefs = getSharedPreferences(PREFS, MODE_PRIVATE);
                prefs.registerOnSharedPreferenceChangeListener(this);
                DisplayManager dm = (DisplayManager) getSystemService(Context.DISPLAY_SERVICE);
                display = dm.createVirtualDisplay("pcity-dashwall", width, height, dpi, surface, 0);
                presentation = new Presentation(DashWallpaperService.this, display.getDisplay());
                web = new WebView(presentation.getContext());
                WebSettings s = web.getSettings();
                s.setJavaScriptEnabled(true);
                s.setDomStorageEnabled(true);
                s.setAllowFileAccess(false);
                s.setAllowContentAccess(false);
                s.setCacheMode(WebSettings.LOAD_DEFAULT);
                web.setBackgroundColor(Color.rgb(245, 245, 247));
                web.setVerticalScrollBarEnabled(false);
                web.setHorizontalScrollBarEnabled(false);
                web.setWebViewClient(new WebViewClient() {
                    @Override
                    public boolean shouldOverrideUrlLoading(WebView v, WebResourceRequest r) {
                        // 대시보드 주소 밖으로는 이동하지 않는다
                        return !DASH_HOST.equals(r.getUrl().getHost());
                    }

                    @Override
                    public void onPageFinished(WebView v, String url) {
                        applyView(); // 페이지가 새로 불러와질 때마다 보기 설정을 다시 적용
                    }
                });
                presentation.setContentView(web);
                presentation.show();
                web.loadUrl(DASH_URL);
            } else {
                // 폴드를 접거나 펼쳐 화면 크기가 바뀐 경우
                display.setSurface(surface);
                display.resize(width, height, dpi);
            }
        }

        private void applyView() {
            if (web == null || prefs == null) return;
            web.evaluateJavascript(viewScript(prefs.getString(KEY_VIEW, "tracks")), null);
        }

        @Override
        public void onSharedPreferenceChanged(SharedPreferences p, String key) {
            if (KEY_VIEW.equals(key)) applyView(); // 앱에서 보기를 바꾸면 바로 반영
        }

        @Override
        public void onVisibilityChanged(boolean visible) {
            super.onVisibilityChanged(visible);
            if (web == null) return;
            if (visible) { web.onResume(); web.resumeTimers(); }
            else { web.onPause(); web.pauseTimers(); }
        }

        @Override
        public Bundle onCommand(String action, int x, int y, int z, Bundle extras, boolean resultRequested) {
            // 홈 화면 빈 곳을 탭하면 페이지에 알린다 (커버 화면 페이지 넘김)
            if (WallpaperManager.COMMAND_TAP.equals(action) && web != null) {
                web.evaluateJavascript("window.onWallTap && window.onWallTap()", null);
            }
            return super.onCommand(action, x, y, z, extras, resultRequested);
        }

        @Override
        public void onSurfaceDestroyed(SurfaceHolder holder) {
            release();
            super.onSurfaceDestroyed(holder);
        }

        @Override
        public void onDestroy() {
            release();
            super.onDestroy();
        }

        private void release() {
            if (prefs != null) { prefs.unregisterOnSharedPreferenceChangeListener(this); prefs = null; }
            if (web != null) { web.destroy(); web = null; }
            if (presentation != null) { presentation.dismiss(); presentation = null; }
            if (display != null) { display.release(); display = null; }
        }
    }
}
