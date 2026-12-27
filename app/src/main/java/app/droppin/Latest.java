package app.droppin;

import android.content.*;
import android.database.Cursor;
import android.net.Uri;
import android.provider.MediaStore.Images.Media;
import android.view.inputmethod.InputContentInfo;

final class Latest {
    // Only search likely screenshot folders and file prefixes. Never fall back to any photo.
    static Uri find(ContentResolver resolver) {
        Uri base = Media.EXTERNAL_CONTENT_URI;
        String[] prefixes = {"screenshot","screen_shot","screen shot","screen-shot",
                "screen capture","screencapture","截屏","屏幕截图","capture d’écran",
                "captura de pantalla","bildschirmfoto","スクリーンショット","스크린샷"};
        StringBuilder where = new StringBuilder();
        String[] args = new String[prefixes.length*2];
        int i = 0;
        for (String prefix : prefixes) {
            if (i > 0) where.append(" OR ");
            where.append("(bucket_display_name LIKE ? OR _display_name LIKE ?)");
            args[i++] = prefix+"%";
            args[i++] = prefix+"%";
        }
        try (Cursor c = resolver.query(base,new String[]{Media._ID},
                "is_pending=0 AND is_trashed=0 AND _size>0 AND ("+where+")",args,
                "date_added DESC, _id DESC")) {
            return c != null && c.moveToFirst() ? ContentUris.withAppendedId(base,c.getLong(0)) : null;
        }
    }
    static InputContentInfo content(ContentResolver resolver,Uri image) {
        String mime = image == null ? null : resolver.getType(image);
        if (mime == null || !mime.startsWith("image/")) return null;
        return new InputContentInfo(image,new ClipDescription("Screenshot",new String[]{mime}),null);
    }
}
