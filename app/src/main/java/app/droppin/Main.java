package app.droppin;

import android.app.*;
import android.content.*;
import android.graphics.Typeface;
import android.net.Uri;
import android.os.*;
import android.provider.Settings;
import android.widget.*;
import static app.droppin.Ui.*;

public class Main extends Activity {
    private LinearLayout page;
    private Button primary;
    private TextView status;
    private Uri pending;
    private boolean busy, active;

    public void onCreate(Bundle state) {
        super.onCreate(state);
        if (state != null) pending = state.getParcelable("pending");
        else if (Intent.ACTION_SEND.equals(getIntent().getAction())) {
            Object value = getIntent().getParcelableExtra(Intent.EXTRA_STREAM);
            if (value instanceof Uri) pending = (Uri)value;
        }
        ScrollView scroll = new ScrollView(this);
        scroll.setBackgroundColor(PAPER);
        scroll.setFitsSystemWindows(true);
        page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        int pad = dp(this,24);
        page.setPadding(pad,pad,pad,pad);
        scroll.addView(page);
        setContentView(scroll);
        line("◩   DropPin", 21, true);
        line("Drag a photo\ninto another app", 34, true);
        line("Pick a photo here or tap Share → DropPin on a screenshot.", 17, false);
        primary = button(this,"Choose image",MINT,INK,this::choose);
        page.addView(primary,-1,dp(this,58));
        status = line("",15,false);
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(pad,0,pad,0);
        card.setBackground(shape(this,0xffe4eee5,22));
        page.addView(card);
        page = card;
        line("Using the floating photo",19,true);
        line("1    Open the destination app.\n\n2    Hold the photo, drag it to the message box and release.\n\n3    If the drop fails, tap Share and choose a compatible app.",16,false);
        line("The photo floats for 10 minutes. Tap × to dismiss it sooner.",14,false);
    }
    TextView line(String text,int size,boolean bold) {
        TextView t = new TextView(this);
        t.setText(text);
        t.setTextSize(size);
        t.setTextColor(INK);
        if (bold) t.setTypeface(Typeface.DEFAULT_BOLD);
        t.setPadding(0,dp(this,12),0,dp(this,16));
        page.addView(t);
        return t;
    }
    protected void onSaveInstanceState(Bundle b) {
        super.onSaveInstanceState(b);
        b.putParcelable("pending",pending);
    }
    protected void onResume() {
        super.onResume();
        active = true;
        boolean enabled = Settings.canDrawOverlays(this);
        primary.setText(enabled ? "Choose image" : "Allow floating photos");
        status.setText(enabled ? "Only the image you select is accessed." :
                "In Settings, select DropPin and allow display over other apps. Then come back here.");
        if (enabled && pending != null && !busy) {
            busy = true;
            primary.setEnabled(false);
            status.setText("Preparing photo…");
            Uri source = pending;
            new Thread(() -> {
                try {
                    Uri image = Images.importImage(this,source);
                    runOnUiThread(() -> {
                        if (!active) { busy = false; primary.setEnabled(true); return; }
                        try {
                            startForegroundService(new Intent(this,Shelf.class).setData(image));
                            finish();
                        } catch (RuntimeException e) { failure(); }
                    });
                } catch (Exception e) { runOnUiThread(this::failure); }
            }).start();
        }
    }
    protected void onPause() { active = false; super.onPause(); }
    private void failure() {
        pending = null;
        primary.setEnabled(true);
        busy = false;
        status.setText("Couldn’t pin this photo. Check permissions or try a PNG or JPEG under 50 MB.");
    }
    void choose() {
        try {
            if (!Settings.canDrawOverlays(this))
                startActivity(new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,Uri.parse("package:"+getPackageName())));
            else startActivityForResult(new Intent(Intent.ACTION_OPEN_DOCUMENT).setType("image/*")
                    .addCategory(Intent.CATEGORY_OPENABLE),1);
        } catch (ActivityNotFoundException e) { status.setText("This device doesn’t support that action."); }
    }
    protected void onActivityResult(int code,int result,Intent data) {
        super.onActivityResult(code,result,data);
        if (code == 1 && result == RESULT_OK && data != null) pending = data.getData();
    }
}
