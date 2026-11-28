package com.liquid.floatbar;

import android.accessibilityservice.AccessibilityService;
import android.accessibilityservice.GestureDescription;
import android.graphics.Path;
import android.view.accessibility.AccessibilityEvent;

public class GlassClickAccessibilityService extends AccessibilityService {

    private static GlassClickAccessibilityService instance;

    @Override
    protected void onServiceConnected() {
        super.onServiceConnected();
        instance = this;
    }

    @Override
    public void onAccessibilityEvent(AccessibilityEvent event) {
        // Không cần xử lý sự kiện nền
    }

    @Override
    public void onInterrupt() {
        // Không cần xử lý đặc biệt
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        if (instance == this) {
            instance = null;
        }
    }

    public static boolean isConnected() {
        return instance != null;
    }

    public static boolean dispatchTapAt(float x, float y) {
        GlassClickAccessibilityService service = instance;
        if (service == null) {
            return false;
        }

        Path clickPath = new Path();
        clickPath.moveTo(x, y);

        GestureDescription.StrokeDescription stroke =
                new GestureDescription.StrokeDescription(clickPath, 0L, 60L);

        GestureDescription.Builder builder = new GestureDescription.Builder();
        builder.addStroke(stroke);

        return service.dispatchGesture(builder.build(), null, null);
    }
}
