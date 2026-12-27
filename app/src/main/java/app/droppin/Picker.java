package app.droppin;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.provider.Settings;
import android.view.inputmethod.InputMethodInfo;
import android.view.inputmethod.InputMethodManager;
import android.widget.*;
import static app.droppin.Ui.*;

// The overlay cannot request a keyboard picker while another app owns input focus.
// Keep this dialog separate from the setup task so dismissing it returns to chat.
public final class Picker extends Activity {
    private boolean requested, lostFocus;
    private TextView label;
    private Button choose;

    protected void onCreate(Bundle state) {
        super.onCreate(state);
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        int gap = dp(this,20);
        box.setPadding(gap,gap,gap,gap);
        box.setBackgroundColor(PAPER);
        label = new TextView(this);
        label.setTextSize(17);
        label.setTextColor(INK);
        label.setPadding(0,0,0,gap);
        box.addView(label,dp(this,260),-2);
        choose = button(this,"Choose keyboard",MINT,INK,this::request);
        box.addView(choose,-1,dp(this,50));
        box.addView(button(this,"Return to chat",INK,PAPER,this::finish),-1,dp(this,50));
        setContentView(box);
    }

    private boolean enabled() {
        for (InputMethodInfo info : getSystemService(InputMethodManager.class).getEnabledInputMethodList())
            if (getPackageName().equals(info.getPackageName())) return true;
        return false;
    }

    protected void onResume() {
        super.onResume();
        if (enabled()) {
            label.setText("Choose DropPin, then tap your chat box if the keyboard stays hidden.");
            choose.setText("Choose keyboard");
        } else {
            label.setText("Enable DropPin alongside Gboard in keyboard settings first.");
            choose.setText("Open keyboard settings");
        }
    }

    public void onWindowFocusChanged(boolean focused) {
        super.onWindowFocusChanged(focused);
        if (requested && !focused) lostFocus = true;
        if (!focused || isFinishing()) return;
        if (lostFocus) { finish(); return; }
        // Wait for the window's input client to register after focus dispatch.
        if (!requested && enabled()) choose.postDelayed(() -> {
            if (hasWindowFocus() && !requested && !isFinishing() && !isDestroyed()) request();
        },250);
    }

    private void request() {
        if (!enabled()) {
            startActivity(new Intent(Settings.ACTION_INPUT_METHOD_SETTINGS));
            return;
        }
        requested = true;
        label.setText("Select DropPin. If no list opens, return to chat and tap the system keyboard icon beside the down arrow.");
        try {
            getSystemService(InputMethodManager.class).showInputMethodPicker();
        } catch (RuntimeException e) {
            label.setText("Return to chat and use the system keyboard icon to choose DropPin.");
        }
    }
}
