package com.liquid.floatbar;

import android.app.Service;
import android.content.Intent;
import android.graphics.PixelFormat;
import android.net.Uri;
import android.os.Build;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.provider.Settings;
import android.util.DisplayMetrics;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.WindowManager;
import android.view.animation.OvershootInterpolator;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import com.liquid.floatbar.R;

public class FloatingGlassService extends Service {

    // Chỉnh 2 số này nếu điểm chạm lệch trái/phải hoặc cao/thấp so với nút TikTok
    private static final int NAV_BOTTOM_OFFSET_DP = 28;
    private static final float[] TAB_X_RATIOS = {
            0.10f, // Nút 1 (Home / Trang chủ)
            0.30f, // Nút 2 (Shop / Bạn bè)
            0.50f, // Nút 3 (+ / Đăng tải)
            0.70f, // Nút 4 (Inbox / Hộp thư)
            0.90f  // Nút 5 (Profile / Hồ sơ)
    };

    private WindowManager windowManager;
    private View floatingView;
    private View glassSlider;
    private WindowManager.LayoutParams params;
    private boolean isAdded = false;
    private boolean isDispatchingTap = false;
    private int currentIndex = 4;

    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable restoreBarRunnable = this::showBarAgain;

    private final int[] tabIds = {
            R.id.tab_home,
            R.id.tab_shop,
            R.id.tab_plus,
            R.id.tab_inbox,
            R.id.tab_profile
    };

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

        int barHeightPx = dpToPx(56);

        params = new WindowManager.LayoutParams(
                WindowManager.LayoutParams.MATCH_PARENT,
                barHeightPx,
                layoutType,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
                        | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
                PixelFormat.TRANSLUCENT
        );

        params.gravity = Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL;
        params.x = 0;
        params.y = dpToPx(10);

        for (int i = 0; i < tabIds.length; i++) {
            final int targetIdx = i;
            TextView tab = floatingView.findViewById(tabIds[i]);
            if (tab != null) {
                tab.setOnClickListener(v -> {
                    if (isDispatchingTap) {
                        return;
                    }
                    currentIndex = targetIdx;
                    slideToIndex(targetIdx, true);
                    triggerAutoTapForIndex(targetIdx);
                });
            }
        }

        Button btnClose = floatingView.findViewById(R.id.btn_close_bar);
        if (btnClose != null) {
            btnClose.setOnClickListener(v -> {
                handler.removeCallbacksAndMessages(null);
                stopSelf();
            });
        }

        try {
            windowManager.addView(floatingView, params);
            isAdded = true;
            floatingView.post(() -> slideToIndex(currentIndex, false));
        } catch (Exception e) {
            e.printStackTrace();
            stopSelf();
        }
    }

    private void triggerAutoTapForIndex(int index) {
        if (!GlassClickAccessibilityService.isConnected()) {
            Toast.makeText(
                    this,
                    "Hãy bật Trợ năng cho LiquidGlassBar để tự nhấn",
                    Toast.LENGTH_SHORT
            ).show();
            return;
        }

        isDispatchingTap = true;
        handler.removeCallbacks(restoreBarRunnable);

        DisplayMetrics metrics = new DisplayMetrics();
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.JELLY_BEAN_MR1) {
            windowManager.getDefaultDisplay().getRealMetrics(metrics);
        } else {
            metrics = getResources().getDisplayMetrics();
        }

        int screenW = metrics.widthPixels;
        int screenH = metrics.heightPixels;

        float ratioX = (index >= 0 && index < TAB_X_RATIOS.length) ? TAB_X_RATIOS[index] : 0.90f;
        float tapX = screenW * ratioX;
        float tapY = screenH - dpToPx(NAV_BOTTOM_OFFSET_DP);

        if (floatingView != null) {
            floatingView.setVisibility(View.INVISIBLE);
        }

        handler.postDelayed(() -> {
            GlassClickAccessibilityService.dispatchTapAt(tapX, tapY);
            handler.postDelayed(restoreBarRunnable, 1500);
        }, 200);
    }

    private void showBarAgain() {
        isDispatchingTap = false;
        if (floatingView != null && isAdded) {
            floatingView.setVisibility(View.VISIBLE);
            floatingView.setAlpha(1f);
            floatingView.setTranslationY(0f);
            floatingView.post(() -> slideToIndex(currentIndex, false));
        }
    }

    private void slideToIndex(int index, boolean animate) {
        if (floatingView == null || glassSlider == null) {
            return;
        }
        TextView targetTab = floatingView.findViewById(tabIds[index]);
        if (targetTab == null || targetTab.getWidth() <= 0) {
            return;
        }

        float targetCenterX = targetTab.getLeft() + targetTab.getWidth() / 2f;
        int pillWidth = Math.max(dpToPx(44), targetTab.getWidth() - dpToPx(6));

        if (glassSlider.getLayoutParams().width != pillWidth) {
            glassSlider.getLayoutParams().width = pillWidth;
            glassSlider.setLayoutParams(glassSlider.getLayoutParams());
        }

        float desiredTranslationX = targetCenterX - (pillWidth / 2f) - glassSlider.getLeft();
        if (animate) {
            glassSlider.animate()
                    .translationX(desiredTranslationX)
                    .scaleX(1.06f)
                    .scaleY(1.05f)
                    .setDuration(200)
                    .setInterpolator(new OvershootInterpolator(1.05f))
                    .withEndAction(() -> glassSlider.animate()
                            .scaleX(1.0f)
                            .scaleY(1.0f)
                            .setDuration(100)
                            .start())
                    .start();
        } else {
            glassSlider.setTranslationX(desiredTranslationX);
        }
    }

    private int dpToPx(int dp) {
        return Math.round(dp * getResources().getDisplayMetrics().density);
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        return START_STICKY;
    }

    @Override
    public void onDestroy() {
        isDispatchingTap = false;
        handler.removeCallbacksAndMessages(null);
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
