package app.droppin;

import android.Manifest;
import android.app.Activity;
import android.content.*;
import android.content.pm.PackageManager;
import android.graphics.Typeface;
import android.net.Uri;
import android.os.*;
import android.provider.Settings;
import android.view.*;
import android.widget.*;
import static app.droppin.Ui.*;

public class Main extends Activity {
    private Button photos, service, keyboard;
    private TextView status;
    static boolean allowed(Context c) {
        return c.checkSelfPermission(Manifest.permission.READ_MEDIA_IMAGES) == PackageManager.PERMISSION_GRANTED;
    }
    private TextView line(LinearLayout parent, String text, int size, boolean bold) {
        TextView v = new TextView(this);
        v.setText(text);
        v.setTextSize(size);
        v.setTextColor(INK);
        if (bold) v.setTypeface(Typeface.DEFAULT_BOLD);
        v.setLineSpacing(dp(this,2),1);
        v.setPadding(0,dp(this,8),0,dp(this,12));
        parent.addView(v);
        return v;
    }
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR);
        ScrollView scroll = new ScrollView(this);
        scroll.setBackgroundColor(PAPER);
        scroll.setFitsSystemWindows(true);
        LinearLayout page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        int pad = dp(this,22);
        page.setPadding(pad,pad,pad,pad);
        scroll.addView(page);
        setContentView(scroll);
        TextView brand = line(page,"DropPin",19,true);
        brand.setCompoundDrawablesWithIntrinsicBounds(app.droppin.R.drawable.pin,0,0,0);
        brand.setCompoundDrawablePadding(dp(this,12));
        line(page,"Insert your latest\nscreenshot",32,true);
        line(page,"In your chat, open the keyboard switcher and choose DropPin. Check the preview, then tap Insert image. Your clipboard stays untouched.",17,false);
        status = line(page,"",15,true);
        photos = button(this,"",MINT,INK,() -> {
            if (allowed(this) || (getPreferences(0).getBoolean("asked",false)
                    && !shouldShowRequestPermissionRationale(Manifest.permission.READ_MEDIA_IMAGES))) {
                startActivity(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,Uri.parse("package:"+getPackageName())));
            } else {
                getPreferences(0).edit().putBoolean("asked",true).apply();
                requestPermissions(new String[]{Manifest.permission.READ_MEDIA_IMAGES,
                    Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED},10);
            }
        });
        page.addView(photos,-1,dp(this,52));
        line(page,"Full access lets DropPin find new screenshots by name or folder. Photos stay on your device until you share them.",15,false);
        keyboard = button(this,"",MINT,INK,() -> startActivity(new Intent(Settings.ACTION_INPUT_METHOD_SETTINGS)));
        page.addView(keyboard,-1,dp(this,52));
        line(page,"Enable DropPin alongside Gboard. A keyboard can access typed text. DropPin checks field type and image support without reading your messages. It tries to return to the previous keyboard after insertion.",15,false);
        service = button(this,"",INK,MINT,() -> startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)));
        page.addView(service,-1,dp(this,52));
        line(page,"Optional shortcut via Accessibility. Tap the green tab to choose a keyboard, or hold until the drag starts and drop the latest screenshot. Turn off DropPin in Accessibility to remove the tab.",15,false);
        line(page,"If the app doesn’t accept images from keyboards, use its attachment menu. Check the draft before sending.",15,false);
    }
    protected void onResume() {
        super.onResume();
        refresh();
    }
    public void onRequestPermissionsResult(int code,String[] p,int[] result) {
        super.onRequestPermissionsResult(code,p,result);
        refresh();
    }
    private void refresh() {
        boolean ready = allowed(this);
        boolean enabled = false;
        for (android.view.inputmethod.InputMethodInfo info : getSystemService(android.view.inputmethod.InputMethodManager.class).getEnabledInputMethodList())
            if (getPackageName().equals(info.getPackageName())) enabled = true;
        status.setText(!ready ? "Step 1 of 2   ·   Allow all photos" :
                enabled ? "Ready   ·   Switch keyboards in your chat" : "Step 2 of 2   ·   Enable the keyboard");
        photos.setText(ready ? "Manage photo access" : "Allow photo access");
        keyboard.setText(enabled ? "Manage keyboards" : "Enable DropPin keyboard");
        service.setText(Tab.running ? "Manage floating tab" : "Optional floating tab");
    }
}
