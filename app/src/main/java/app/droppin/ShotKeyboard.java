package app.droppin;

import android.content.*;
import android.graphics.Bitmap;
import android.inputmethodservice.InputMethodService;
import android.net.Uri;
import android.os.SystemClock;
import android.text.InputType;
import android.util.Size;
import android.view.*;
import android.view.inputmethod.*;
import android.widget.*;
import java.util.function.Consumer;
import static app.droppin.Ui.*;

public class ShotKeyboard extends InputMethodService {
    // Android stops waiting for the app's answer after two seconds, though the image may still arrive.
    private static final int NO_ANSWER_MS = 1900;
    private static final String REFUSED = "This app refused the image. Use + → Photos.",
            NO_ANSWER = "The app didn’t answer in time. Check your draft. If the image isn’t there, use + → Photos.";
    private ImageView preview;
    private TextView status;
    private Button insert;
    private InputContentInfo image;
    private int generation;
    private boolean active, oneTap;

    // One-tap state, shared with the Tab service. Main thread only.
    private static ShotKeyboard live;
    private static InputContentInfo queued;
    private static String queuedPackage;
    private static Consumer<String> reply;

    // Reports null once the editor accepts the image, or a message explaining the failure.
    static void attach(InputContentInfo item,String targetPackage,Consumer<String> done) {
        queued = item;
        queuedPackage = targetPackage;
        reply = done;
        if (live != null) live.deliver();
    }
    static void cancel() {
        queued = null;
        queuedPackage = null;
        reply = null;
        if (live != null) live.oneTap = false;
    }
    // Unlike switching by id, this also restores the previous keyboard's language.
    static boolean restorePrevious() { return live != null && live.switchToPreviousInputMethod(); }

    public void onCreate() {
        super.onCreate();
        live = this;
    }
    public void onDestroy() {
        if (live == this) live = null;
        super.onDestroy();
    }
    public void onStartInput(EditorInfo info,boolean restarting) {
        super.onStartInput(info,restarting);
        if (queued != null) deliver();
    }
    private void deliver() {
        InputConnection ic = getCurrentInputConnection();
        EditorInfo editor = getCurrentInputEditorInfo();
        // Keep waiting: the editor may connect later, and Tab enforces the timeout.
        if (queued == null || ic == null || editor == null) return;
        InputContentInfo item = queued;
        Consumer<String> done = reply;
        String target = queuedPackage;
        cancel();
        oneTap = true;
        String problem = target != null && !target.equals(editor.packageName)
                ? "The chat changed. Tap its message box and try again."
                : problem(editor,item.getDescription().getMimeType(0));
        if (problem == null) problem = commit(ic,item);
        done.accept(problem);
    }
    static String problem(EditorInfo editor,String mime) {
        if (password(editor.inputType)) return "Password field. Nothing was inserted.";
        if (supports(editor,mime)) return null;
        return editor.inputType == InputType.TYPE_NULL ? "Tap the message box first, then tap DropPin."
                : "This box doesn’t accept images from keyboards. Use + → Photos.";
    }
    private static boolean supports(EditorInfo editor,String mime) {
        if (editor.contentMimeTypes != null) for (String type : editor.contentMimeTypes)
            if (type != null && ClipDescription.compareMimeTypes(mime,type)) return true;
        return false;
    }
    // Returns null once the app takes the image, or a message explaining the failure.
    private static String commit(InputConnection ic,InputContentInfo item) {
        long start = SystemClock.uptimeMillis();
        try {
            if (ic.commitContent(item,InputConnection.INPUT_CONTENT_GRANT_READ_URI_PERMISSION,null)) return null;
        } catch (RuntimeException e) { return REFUSED; }
        return SystemClock.uptimeMillis()-start < NO_ANSWER_MS ? REFUSED : NO_ANSWER;
    }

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
        if (active) show();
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
        if (preview != null) show();
    }
    private void show() {
        if (oneTap || queued != null) disable("Attaching screenshot…");
        else refresh();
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
                InputContentInfo item = Latest.content(r,u);
                if (item == null) throw new java.io.IOException();
                String mime = item.getDescription().getMimeType(0);
                Bitmap thumb = r.loadThumbnail(u,new Size(320,420),null);
                new android.os.Handler(getMainLooper()).post(() -> {
                    if (token != generation || !active || editor != getCurrentInputEditorInfo()) return;
                    preview.setImageBitmap(thumb);
                    if (!supports(editor,mime)) {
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
        String problem = commit(ic,image);
        if (problem == null) {
            disable("Check for the attachment in your chat.");
            back();
        } else {
            disable(problem);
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
