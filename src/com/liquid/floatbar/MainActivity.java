package com.liquid.floatbar;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.view.Gravity;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.Toast;

public class MainActivity extends Activity {

    private static final int REQUEST_OVERLAY_PERMISSION = 1001;
    private boolean waitingForPermission = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        FrameLayout root = new FrameLayout(this);
        root.setBackgroundColor(Color.parseColor("#10141D"));

        Button btn = new Button(this);
        btn.setText("Bật Thanh Kính Lơ Lửng");
        btn.setTextColor(Color.WHITE);
        btn.setPadding(48, 28, 48, 28);

        GradientDrawable bg = new GradientDrawable();
        bg.setColor(Color.parseColor("#2B6CBD"));
        bg.setCornerRadius(40f);
        btn.setBackground(bg);

        FrameLayout.LayoutParams params = new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.WRAP_CONTENT,
                FrameLayout.LayoutParams.WRAP_CONTENT,
                Gravity.CENTER
        );
        btn.setLayoutParams(params);

        btn.setOnClickListener(v -> {
            if (!canDrawOverlays()) {
                waitingForPermission = true;
                Intent intent = new Intent(
                        Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                        Uri.parse("package:" + getPackageName())
                );
                Toast.makeText(this, "Hãy bật quyền Hiển thị trên ứng dụng khác", Toast.LENGTH_SHORT).show();
                startActivityForResult(intent, REQUEST_OVERLAY_PERMISSION);
            } else {
                startFloatingService();
            }
        });

        root.addView(btn);
        setContentView(root);
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (waitingForPermission) {
            waitingForPermission = false;
            if (canDrawOverlays()) {
                startFloatingService();
            } else {
                Toast.makeText(this, "Chưa cấp quyền hiển thị trên ứng dụng khác", Toast.LENGTH_SHORT).show();
            }
        }
    }

    private boolean canDrawOverlays() {
        return Build.VERSION.SDK_INT < Build.VERSION_CODES.M || Settings.canDrawOverlays(this);
    }

    private void startFloatingService() {
        Intent serviceIntent = new Intent(this, FloatingGlassService.class);
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                startForegroundService(serviceIntent);
            } else {
                startService(serviceIntent);
            }
            Toast.makeText(this, "Đã bật thanh nổi", Toast.LENGTH_SHORT).show();
        } catch (Exception e) {
            Toast.makeText(this, "Lỗi bật service: " + e.getMessage(), Toast.LENGTH_SHORT).show();
        }
    }
}
