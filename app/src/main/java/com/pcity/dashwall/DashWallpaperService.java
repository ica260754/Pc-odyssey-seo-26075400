package com.pcity.dashwall;

import android.app.Presentation;
import android.app.WallpaperManager;
import android.content.Context;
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

    @Override
    public Engine onCreateEngine() {
        return new DashEngine();
    }

    class DashEngine extends Engine {
        private VirtualDisplay display;
        private Presentation presentation;
        private WebView web;

        @Override
        public void onSurfaceChanged(SurfaceHolder holder, int format, int width, int height) {
            super.onSurfaceChanged(holder, format, width, height);
            int dpi = getResources().getDisplayMetrics().densityDpi;
            Surface surface = holder.getSurface();
            if (display == null) {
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
            if (web != null) { web.destroy(); web = null; }
            if (presentation != null) { presentation.dismiss(); presentation = null; }
            if (display != null) { display.release(); display = null; }
        }
    }
}
