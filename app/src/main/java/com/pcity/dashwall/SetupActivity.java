package com.pcity.dashwall;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.WallpaperInfo;
import android.app.WallpaperManager;
import android.content.ComponentName;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;

/**
 * 앱 아이콘을 누르면 보기 선택 창을 띄운다.
 * - 팔로우업만: 접은 화면에서 시계 + 식재료, 식기, 특수기물만 고정
 * - 전체 순환: 기존처럼 세 페이지를 번갈아 표시
 * 배경화면이 아직 적용되지 않았으면 고른 뒤 적용 화면으로 넘어간다.
 */
public class SetupActivity extends Activity {
    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        final SharedPreferences prefs = getSharedPreferences(DashWallpaperService.PREFS, MODE_PRIVATE);
        final String[] keys = { "tracks", "all" };
        final String[] labels = { "팔로우업만 (시계 + 식재료, 식기, 특수기물)", "전체 3페이지 순환" };
        int cur = "all".equals(prefs.getString(DashWallpaperService.KEY_VIEW, "tracks")) ? 1 : 0;
        final boolean active = isActive();

        new AlertDialog.Builder(this, android.R.style.Theme_DeviceDefault_Light_Dialog_Alert)
            .setTitle("접은 화면 보기")
            .setSingleChoiceItems(labels, cur, (d, which) -> {
                prefs.edit().putString(DashWallpaperService.KEY_VIEW, keys[which]).apply();
                d.dismiss();
                if (!active) openPicker();
                finish();
            })
            .setNeutralButton(active ? "배경화면 다시 적용" : "배경화면 적용", (d, w) -> { openPicker(); finish(); })
            .setOnCancelListener(d -> finish())
            .show();
    }

    private boolean isActive() {
        WallpaperInfo info = WallpaperManager.getInstance(this).getWallpaperInfo();
        return info != null && getPackageName().equals(info.getPackageName());
    }

    private void openPicker() {
        Intent i = new Intent(WallpaperManager.ACTION_CHANGE_LIVE_WALLPAPER);
        i.putExtra(WallpaperManager.EXTRA_LIVE_WALLPAPER_COMPONENT,
                new ComponentName(this, DashWallpaperService.class));
        try {
            startActivity(i);
        } catch (Exception e) {
            startActivity(new Intent(WallpaperManager.ACTION_LIVE_WALLPAPER_CHOOSER));
        }
    }
}
