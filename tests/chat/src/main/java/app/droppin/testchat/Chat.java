package app.droppin.testchat;

import android.app.Activity;
import android.graphics.ImageDecoder;
import android.os.Bundle;
import android.text.InputType;
import android.util.Log;
import android.view.ContentInfo;
import android.view.View;
import android.widget.*;

// Stand-in for a chat app, with boxes that accept images, refuse them, and hold passwords.
public class Chat extends Activity {
    private TextView log;
    private ImageView attachment;

    protected void onCreate(Bundle state) {
        super.onCreate(state);
        LinearLayout page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        page.setFitsSystemWindows(true);
        EditText images = box(page,"Accepts images",InputType.TYPE_CLASS_TEXT);
        images.setOnReceiveContentListener(new String[]{"image/*"},this::receive);
        box(page,"Text only",InputType.TYPE_CLASS_TEXT);
        box(page,"Password",InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
        log = new TextView(this);
        log.setText("No attachment");
        page.addView(log);
        attachment = new ImageView(this);
        page.addView(attachment,-1,400);
        setContentView(page);
    }
    private EditText box(LinearLayout page,String name,int type) {
        EditText field = new EditText(this);
        field.setHint(name);
        field.setContentDescription(name);
        field.setInputType(type);
        page.addView(field);
        return field;
    }
    private ContentInfo receive(View view,ContentInfo content) {
        if (content.getClip().getItemAt(0).getUri() == null) return content;
        try {
            attachment.setImageDrawable(ImageDecoder.decodeDrawable(ImageDecoder.createSource(
                    getContentResolver(),content.getClip().getItemAt(0).getUri())));
            report("Attached "+content.getClip().getItemAt(0).getUri());
        } catch (java.io.IOException | SecurityException e) {
            report("Unreadable image: "+e);
        }
        return null;
    }
    private void report(String text) {
        log.setText(text);
        Log.i("DropPinTestChat",text);
    }
}
