package app.droppin;

import android.content.*;
import android.graphics.Bitmap;
import android.inputmethodservice.InputMethodService;
import android.net.Uri;
import android.text.InputType;
import android.util.Size;
import android.view.*;
import android.view.inputmethod.*;
import android.widget.*;
import static app.droppin.Ui.*;

public class ShotKeyboard extends InputMethodService {
    private ImageView preview;
    private TextView status;
    private Button insert;
    private InputContentInfo image;
    private int generation;
    private boolean active;

    public boolean onEvaluateFullscreenMode() { return false; }

    public View onCreateInputView() {
        LinearLayout root = new LinearLayout(this);
        root.setBackgroundColor(PAPER);
        root.setOrientation(LinearLayout.VERTICAL);
        int gap = dp(this,12);
        root.setPadding(gap,gap,gap,gap);
        LinearLayout row = new LinearLayout(this);
        row.setGravity(Gravity.CENTER_VERTICAL);
        preview = new ImageView(this);
        preview.setContentDescription("Latest screenshot");
        preview.setBackground(shape(this,0xffdfebe2,12));
        preview.setOnClickListener(v -> refresh());
        row.addView(preview,dp(this,80),dp(this,106));
        status = new TextView(this);
        status.setPadding(gap,0,0,0);
        status.setTextColor(INK);
        status.setTextSize(16);
        row.addView(status,new LinearLayout.LayoutParams(0,-2,1));
        root.addView(row);
        LinearLayout actions = new LinearLayout(this);
        Button back = button(this,"Back to typing",INK,MINT,this::back);
        actions.addView(back,new LinearLayout.LayoutParams(0,dp(this,50),1));
        insert = button(this,"Insert image",MINT,INK,this::sendImage);
        LinearLayout.LayoutParams right = new LinearLayout.LayoutParams(0,dp(this,50),1);
        right.leftMargin = gap;
        actions.addView(insert,right);
        root.addView(actions);
        ((LinearLayout.LayoutParams)actions.getLayoutParams()).topMargin = gap;
        disable("Loading screenshot…");
        if (active) refresh();
        return root;
    }

    private void disable(String message) {
        image = null;
        insert.setEnabled(false);
        insert.setAlpha(0.45f);
        status.setText(message);
    }

    public void onStartInputView(EditorInfo info,boolean restarting) {
        super.onStartInputView(info,restarting);
        active = true;
        if (preview != null) refresh();
    }
    public void onFinishInputView(boolean finishing) {
        active = false;
        generation++;
        if (preview != null) {
            preview.setImageDrawable(null);
            disable("Choose a chat field");
        }
        super.onFinishInputView(finishing);
    }
    private void refresh() {
        if (!active) return;
        int token = ++generation;
        preview.setImageDrawable(null);
        disable("Loading screenshot…");
        EditorInfo editor = getCurrentInputEditorInfo();
        if (editor == null || password(editor.inputType)) {
            disable("Choose a non-password field."); return;
        }
        if (!Main.allowed(this)) { disable("Open DropPin and allow full photo access."); return; }
        new Thread(() -> {
            try {
                ContentResolver r = getContentResolver();
                Uri u = Latest.find(r);
                if (u == null) throw new java.io.IOException();
                String mime = r.getType(u);
                if (mime == null || !mime.startsWith("image/")) throw new java.io.IOException();
                Bitmap thumb = r.loadThumbnail(u,new Size(320,420),null);
                InputContentInfo item = new InputContentInfo(u,new ClipDescription("Screenshot",new String[]{mime}),null);
                new android.os.Handler(getMainLooper()).post(() -> {
                    if (token != generation || !active || editor != getCurrentInputEditorInfo()) return;
                    preview.setImageBitmap(thumb);
                    boolean supported = false;
                    if (editor.contentMimeTypes != null) for (String type : editor.contentMimeTypes)
                        if (type != null && ClipDescription.compareMimeTypes(mime,type)) supported=true;
                    if (!supported) {
                        disable("This field doesn’t advertise support for this image. Use + → Photos in the chat.");
                        return;
                    }
                    image = item;
                    status.setText("Latest screenshot\nTap the preview to refresh.");
                    insert.setEnabled(true);
                    insert.setAlpha(1f);
                });
            } catch (Exception e) {
                new android.os.Handler(getMainLooper()).post(() -> {
                    if (token == generation) disable("No readable screenshot. Tap the preview area to retry.");
                });
            }
        }).start();
    }
    private void sendImage() {
        InputConnection ic = getCurrentInputConnection();
        EditorInfo editor = getCurrentInputEditorInfo();
        if (ic == null || editor == null || password(editor.inputType) || image == null) return;
        boolean accepted = false;
        try {
            accepted = ic.commitContent(image,InputConnection.INPUT_CONTENT_GRANT_READ_URI_PERMISSION,null);
        } catch (RuntimeException ignored) {}
        if (accepted) {
            disable("Check for the attachment in your chat.");
            back();
        } else {
            disable("Image request failed. Use + → Photos in the chat.");
        }
    }
    private void back() {
        if (!switchToPreviousInputMethod()) getSystemService(InputMethodManager.class).showInputMethodPicker();
    }
    private static boolean password(int type) {
        int kind = type & InputType.TYPE_MASK_CLASS, v = type & InputType.TYPE_MASK_VARIATION;
        return (kind == InputType.TYPE_CLASS_NUMBER && v == InputType.TYPE_NUMBER_VARIATION_PASSWORD)
            || (kind == InputType.TYPE_CLASS_TEXT && (v == InputType.TYPE_TEXT_VARIATION_PASSWORD
            || v == InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD || v == InputType.TYPE_TEXT_VARIATION_WEB_PASSWORD));
    }
}
