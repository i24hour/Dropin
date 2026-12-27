package app.droppin;

import android.accessibilityservice.*;
import android.app.KeyguardManager;
import android.content.*;
import android.graphics.PixelFormat;
import android.net.Uri;
import android.os.*;
import android.provider.Settings;
import android.view.*;
import android.view.accessibility.AccessibilityEvent;
import android.view.inputmethod.*;
import android.widget.*;
import static app.droppin.Ui.*;

public class Tab extends AccessibilityService {
    static boolean running;
    private static final int NO_BOX_TIMEOUT_MS = 5000, TIMEOUT_MS = 10000, MESSAGE_MS = 3500;
    private ImageButton icon;
    private TextView message;
    private boolean busy;
    private String previous;
    private WindowManager windows;
    private final Handler ui = new Handler(Looper.getMainLooper());
    private final Runnable hide = this::hideMessage;
    private final Runnable timeout = () -> finish("Couldn’t reach the message box. Tap it, then tap DropPin again.");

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
        icon.setContentDescription("Attach latest screenshot. Hold and drag to drop it.");
        icon.setOnClickListener(v -> attach());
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
                    if (clip == null) { say("No saved screenshot found"); return; }
                    try {
                        if (v.startDragAndDrop(clip,new View.DragShadowBuilder(v),null,
                                View.DRAG_FLAG_GLOBAL | View.DRAG_FLAG_GLOBAL_URI_READ)) return;
                    } catch (RuntimeException ignored) {}
                    say("This app doesn’t allow dragging here");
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
    private void attach() {
        if (busy || locked()) return;
        if (!Main.allowed(this)) {
            say("Allow all photos first");
            startActivity(new Intent(this,Main.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
            return;
        }
        android.accessibilityservice.InputMethod input = getInputMethod();
        EditorInfo field = input == null || !input.getCurrentInputStarted() ? null : input.getCurrentInputEditorInfo();
        busy = true;
        icon.setAlpha(0.5f);
        new Thread(() -> {
            InputContentInfo found = null;
            try {
                found = Latest.content(getContentResolver(),Latest.find(getContentResolver()));
            } catch (RuntimeException ignored) {}
            final InputContentInfo item = found;
            ui.post(() -> insert(item,field));
        }).start();
    }
    // Only the active keyboard may insert images, so borrow that role and hand it straight back.
    private void insert(InputContentInfo item,EditorInfo field) {
        if (icon == null) return;
        if (item == null) { finish("No saved screenshot found. Wait a moment and try again."); return; }
        String problem = field == null ? null : ShotKeyboard.problem(field,item.getDescription().getMimeType(0));
        if (problem != null) { finish(problem); return; }
        String ours = new ComponentName(this,ShotKeyboard.class).flattenToShortString();
        String current = Settings.Secure.getString(getContentResolver(),Settings.Secure.DEFAULT_INPUT_METHOD);
        ui.postDelayed(timeout,field == null ? NO_BOX_TIMEOUT_MS : TIMEOUT_MS);
        // Finish later so this keyboard is not torn down inside its own callback.
        ShotKeyboard.attach(item,field == null ? null : field.packageName,result -> {
            ui.removeCallbacks(timeout);
            ui.post(() -> finish(result));
        });
        if (ours.equals(current)) return;
        SoftKeyboardController keyboards = getSoftKeyboardController();
        if (keyboards.setInputMethodEnabled(ours,true) != SoftKeyboardController.ENABLE_IME_SUCCESS) {
            finish("Enable the DropPin keyboard in Settings first.");
            return;
        }
        previous = current;
        if (!keyboards.switchToInputMethod(ours)) finish("Android blocked the keyboard switch. Try again.");
    }
    private void finish(String problem) {
        if (!busy) return;
        ui.removeCallbacks(timeout);
        ShotKeyboard.cancel();
        if (previous != null && !ShotKeyboard.restorePrevious()
                && !getSoftKeyboardController().switchToInputMethod(previous))
            getSystemService(InputMethodManager.class).showInputMethodPicker();
        previous = null;
        busy = false;
        if (icon != null) icon.setAlpha(1f);
        say(problem == null ? "Screenshot added. Check it before sending." : problem);
    }
    private boolean locked() { return getSystemService(KeyguardManager.class).isKeyguardLocked(); }
    // Android hides toasts from background apps without notification permission, so draw our own.
    private void say(String text) {
        hideMessage();
        message = new TextView(this);
        message.setText(text);
        message.setTextColor(MINT);
        message.setTextSize(15);
        message.setBackground(shape(this,INK,16));
        int pad = dp(this,14);
        message.setPadding(pad,pad,pad,pad);
        message.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        WindowManager.LayoutParams p = new WindowManager.LayoutParams(-2,-2,
                WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE | WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE,
                PixelFormat.TRANSLUCENT);
        p.gravity = Gravity.TOP | Gravity.CENTER_HORIZONTAL;
        p.y = dp(this,72);
        windows.addView(message,p);
        ui.postDelayed(hide,MESSAGE_MS);
    }
    private void hideMessage() {
        ui.removeCallbacks(hide);
        if (message != null) windows.removeView(message);
        message = null;
    }
    public void onDestroy() {
        running=false;
        ui.removeCallbacks(timeout);
        ShotKeyboard.cancel();
        if (previous != null) ShotKeyboard.restorePrevious();
        if (windows != null) hideMessage();
        if (icon != null && icon.isAttachedToWindow()) windows.removeView(icon);
        icon=null;
        super.onDestroy();
    }
}
