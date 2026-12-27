package app.droppin;

import android.accessibilityservice.*;
import android.app.KeyguardManager;
import android.content.*;
import android.graphics.PixelFormat;
import android.net.Uri;
import android.os.*;
import android.text.InputType;
import android.view.*;
import android.view.accessibility.AccessibilityEvent;
import android.view.inputmethod.EditorInfo;
import android.widget.*;
import static app.droppin.Ui.*;

public class Tab extends AccessibilityService {
    static boolean running;
    private ImageButton icon;
    private boolean busy;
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
        icon.setContentDescription("Paste latest screenshot. Hold to turn off.");
        icon.setOnClickListener(v -> paste());
        icon.setOnLongClickListener(v -> {
            toast("DropPin turned off");
            disableSelf();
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
    private void paste() {
        if (busy || locked()) return;
        if (!Main.allowed(this)) { toast("Open DropPin and allow all photos"); return; }
        InputMethod input = getInputMethod();
        EditorInfo target = input == null ? null : input.getCurrentInputEditorInfo();
        if (target != null && password(target.inputType)) { toast("Password field. Paste skipped."); return; }
        busy=true;
        icon.setAlpha(0.5f);
        new Thread(() -> {
            try {
                Uri image = Latest.find(getContentResolver());
                ClipData clip = image == null ? null : ClipData.newUri(getContentResolver(),"Screenshot",image);
                ui.post(() -> deliver(target,clip));
            } catch (RuntimeException e) {
                ui.post(() -> { if (icon != null) { reset(); toast("Couldn’t read screenshots. Check photo access."); } });
            }
        }).start();
    }
    static boolean password(int type) {
        int kind=type & InputType.TYPE_MASK_CLASS, v=type & InputType.TYPE_MASK_VARIATION;
        return (kind == InputType.TYPE_CLASS_NUMBER && v == InputType.TYPE_NUMBER_VARIATION_PASSWORD)
            || (kind == InputType.TYPE_CLASS_TEXT && (v == InputType.TYPE_TEXT_VARIATION_PASSWORD
            || v == InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD || v == InputType.TYPE_TEXT_VARIATION_WEB_PASSWORD));
    }
    private void deliver(EditorInfo target,ClipData clip) {
        if (icon == null) return;
        reset();
        if (locked()) return;
        if (clip == null) { toast("No saved screenshot found. Wait a moment and retry."); return; }
        PersistableBundle extras = new PersistableBundle();
        extras.putBoolean(ClipDescription.EXTRA_IS_SENSITIVE,true);
        clip.getDescription().setExtras(extras);
        try {
            getSystemService(ClipboardManager.class).setPrimaryClip(clip);
        } catch (RuntimeException e) { toast("Couldn’t copy screenshot"); return; }
        InputMethod input = getInputMethod();
        if (target != null && input != null && input.getCurrentInputEditorInfo() == target
                && input.getCurrentInputConnection() != null && !password(target.inputType)) {
            try {
                input.getCurrentInputConnection().performContextMenuAction(android.R.id.paste);
                return;
            } catch (RuntimeException ignored) {}
        }
        toast("Screenshot copied. Tap the chat box and paste.");
    }
    private void reset() { busy=false; icon.setAlpha(1f); }
    private void toast(String text) { Toast.makeText(this,text,Toast.LENGTH_SHORT).show(); }
    public void onDestroy() {
        running=false;
        if (icon != null && icon.isAttachedToWindow()) windows.removeView(icon);
        icon=null;
        super.onDestroy();
    }
}
