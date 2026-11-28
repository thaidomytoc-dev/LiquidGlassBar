package com.liquid.floatbar;

import android.app.Service;
import android.content.Intent;
import android.graphics.PixelFormat;
import android.net.Uri;
import android.os.Build;
import android.os.IBinder;
import android.provider.Settings;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.WindowManager;
import android.view.animation.OvershootInterpolator;
import android.widget.Button;
import android.widget.TextView;

import com.liquid.floatbar.R;

public class FloatingGlassService extends Service {

    private WindowManager windowManager;
    private View floatingView;
    private View glassSlider;
    private WindowManager.LayoutParams params;
    private boolean isAdded = false;

    @Override
    public void onCreate() {
        super.onCreate();
        windowManager = (WindowManager) getSystemService(WINDOW_SERVICE);
        if (windowManager == null) {
            stopSelf();
            return;
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M && !Settings.canDrawOverlays(this)) {
            Intent intent = new Intent(
                    Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                    Uri.parse("package:" + getPackageName())
            );
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(intent);
            stopSelf();
            return;
        }

        floatingView = LayoutInflater.from(this).inflate(R.layout.layout_liquid_glass, null);
        glassSlider = floatingView.findViewById(R.id.glass_slider);

        int layoutType = Build.VERSION.SDK_INT >= Build.VERSION_CODES.O
                ? WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
                : WindowManager.LayoutParams.TYPE_PHONE;

        params = new WindowManager.LayoutParams(
                WindowManager.LayoutParams.MATCH_PARENT,
                WindowManager.LayoutParams.WRAP_CONTENT,
                layoutType,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
                PixelFormat.TRANSLUCENT
        );

        params.gravity = Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL;
        params.x = 0;
        params.y = 12;

        bindTab(floatingView.findViewById(R.id.tab_home), 0);
        bindTab(floatingView.findViewById(R.id.tab_shop), 1);
        bindTab(floatingView.findViewById(R.id.tab_plus), 2);
        bindTab(floatingView.findViewById(R.id.tab_inbox), 3);
        bindTab(floatingView.findViewById(R.id.tab_profile), 4);

        Button btnClose = floatingView.findViewById(R.id.btn_close_bar);
        if (btnClose != null) {
            btnClose.setOnClickListener(v -> stopSelf());
        }

        try {
            windowManager.addView(floatingView, params);
            isAdded = true;
            floatingView.post(() -> slideToIndex(4, false));
        } catch (Exception e) {
            e.printStackTrace();
            stopSelf();
        }
    }

    private void bindTab(TextView tab, int index) {
        if (tab == null) {
            return;
        }
        tab.setOnClickListener(v -> slideToIndex(index, true));
    }

    private void slideToIndex(int index, boolean animate) {
        if (floatingView == null || glassSlider == null) {
            return;
        }
        int totalWidth = floatingView.getWidth() - floatingView.getPaddingLeft() - floatingView.getPaddingRight();
        if (totalWidth <= 0) {
            return;
        }
        float slotWidth = totalWidth / 5f;
        float sliderWidth = Math.max(48f, slotWidth - 8f);

        glassSlider.getLayoutParams().width = (int) sliderWidth;
        glassSlider.requestLayout();

        float targetX = index * slotWidth + (slotWidth - sliderWidth) / 2f;
        if (animate) {
            glassSlider.animate()
                    .translationX(targetX)
                    .scaleY(1.06f)
                    .setDuration(240)
                    .setInterpolator(new OvershootInterpolator(1.1f))
                    .withEndAction(() -> glassSlider.animate().scaleY(1.0f).setDuration(120).start())
                    .start();
        } else {
            glassSlider.setTranslationX(targetX);
        }
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        return START_STICKY;
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        if (isAdded && floatingView != null && windowManager != null) {
            try {
                windowManager.removeView(floatingView);
            } catch (Exception ignored) {
            }
        }
        floatingView = null;
        glassSlider = null;
        isAdded = false;
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }
}
