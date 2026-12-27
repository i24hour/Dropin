package app.droppin;

import android.accessibilityservice.*;
import android.app.KeyguardManager;
import android.content.*;
import android.graphics.PixelFormat;
import android.net.Uri;
import android.os.*;

import android.view.*;
import android.view.accessibility.AccessibilityEvent;
import android.widget.*;
import static app.droppin.Ui.*;

public class Tab extends AccessibilityService {
    static boolean running;
    private ImageButton icon;
    
    private WindowManager windows;
    private final Handler ui = new Handler(Looper.getMainLooper());

    public void onAccessibilityEvent(AccessibilityEvent ignored) {}
    public void onInterrupt() {}

    protected void onServiceConnected() {
        if (icon != null) return;
        windows = getSystemService(WindowManager.class);
        int side = dp(this,54);
        WindowManager.LayoutParams p = new WindowManager.LayoutParams(side,side,
                WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
                PixelFormat.TRANSLUCENT);
        p.gravity = Gravity.RIGHT | Gravity.TOP;
        p.x = dp(this,8);
        p.y = getResources().getDisplayMetrics().heightPixels * 35 / 100;
        icon = new ImageButton(this);
        icon.setImageResource(R.drawable.pin);
        icon.setBackground(shape(this,INK,19));
        icon.setClipToOutline(true);
        icon.setContentDescription("Choose keyboard. Hold and drag for screenshot.");
        icon.setOnClickListener(v -> {
            if (locked()) return;
            try {
                startActivity(new Intent(this,Picker.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
            } catch (RuntimeException e) { toast("Choose DropPin with the system keyboard icon"); }
        });
        icon.setOnLongClickListener(v -> {
            if (locked() || !Main.allowed(this)) return true;
            new Thread(() -> {
                ClipData data = null;
                try {
                    Uri u = Latest.find(getContentResolver());
                    if (u != null) data = ClipData.newUri(getContentResolver(),"Screenshot",u);
                } catch (RuntimeException ignored) {}
                final ClipData clip = data;
                ui.post(() -> {
                    if (locked() || icon != v || !v.isPressed()) return;
                    if (clip == null) { toast("No saved screenshot found"); return; }
                    try {
                        if (v.startDragAndDrop(clip,new View.DragShadowBuilder(v),null,
                                View.DRAG_FLAG_GLOBAL | View.DRAG_FLAG_GLOBAL_URI_READ)) return;
                    } catch (RuntimeException ignored) {}
                    toast("Use the keyboard switcher instead");
                });
            }).start();
            return true;
        });
        icon.setOnTouchListener(new View.OnTouchListener() {
            float x,y;
            int left,top;
            boolean moving;
            public boolean onTouch(View v, MotionEvent e) {
                switch (e.getActionMasked()) {
                    case MotionEvent.ACTION_DOWN:
                        x=e.getRawX(); y=e.getRawY(); left=p.x; top=p.y; moving=false;
                        break;
                    case MotionEvent.ACTION_MOVE:
                        int dx=Math.round(e.getRawX()-x), dy=Math.round(e.getRawY()-y);
                        if (!moving && Math.hypot(dx,dy)>ViewConfiguration.get(Tab.this).getScaledTouchSlop()) {
                            moving=true;
                            v.cancelLongPress();
                            v.setPressed(false);
                        }
                        if (moving) {
                            android.graphics.Rect r=windows.getCurrentWindowMetrics().getBounds();
                            p.x=Math.max(0,Math.min(r.width()-side,left-dx));
                            p.y=Math.max(0,Math.min(r.height()-side,top+dy));
                            windows.updateViewLayout(v,p);
                        }
                        break;
                }
                return moving;
            }
        });
        windows.addView(icon,p);
        running=true;
    }
    private boolean locked() { return getSystemService(KeyguardManager.class).isKeyguardLocked(); }
    private void toast(String text) { Toast.makeText(this,text,Toast.LENGTH_SHORT).show(); }
    public void onDestroy() {
        running=false;
        if (icon != null && icon.isAttachedToWindow()) windows.removeView(icon);
        icon=null;
        super.onDestroy();
    }
}
