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
    private Button photos, service;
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
        line(page,"Paste your latest\nscreenshot",32,true);
        line(page,"Take a screenshot, tap the chat box, then tap the floating photo icon. Check the attachment before sending.",17,false);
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
        line(page,"Choose full photo access so new screenshots are visible. DropPin looks for screenshot names and folders only when you tap. It replaces your clipboard.",15,false);
        service = button(this,"",INK,MINT,() -> startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)));
        page.addView(service,-1,dp(this,52));
        line(page,"Under Downloaded apps, select DropPin. Accessibility lets the tab request Paste. It can expose typed content. DropPin checks editor details without reading messages or pressing Send.",15,false);
        line(page,"Move the tab by dragging it. Hold to turn it off. If paste fails, try your keyboard’s clipboard or attach the screenshot from Photos.",15,false);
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
        status.setText(!ready ? "Step 1 of 2   ·   Allow all photos" :
                Tab.running ? "Ready   ·   Open your chat" : "Step 2 of 2   ·   Enable DropPin");
        photos.setText(ready ? "Manage photo access" : "Allow photo access");
        service.setText(Tab.running ? "Manage floating tab" : "Enable floating tab");
        service.setEnabled(ready || Tab.running);
        service.setAlpha(service.isEnabled() ? 1f : 0.5f);
    }
}
