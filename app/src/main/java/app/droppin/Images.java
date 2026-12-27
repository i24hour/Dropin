package app.droppin;

import android.content.*;
import android.database.*;
import android.graphics.*;
import android.net.Uri;
import android.os.ParcelFileDescriptor;
import android.provider.OpenableColumns;
import android.webkit.MimeTypeMap;
import java.io.*;
import java.util.UUID;

public class Images extends ContentProvider {
    static File file(Context c, Uri u) {
        String key = u.getLastPathSegment();
        if (key == null || !key.matches("[0-9a-f-]{36}\\.[a-z0-9]+"))
            throw new IllegalArgumentException();
        return new File(c.getCacheDir(), key);
    }

    static Uri importImage(Context c, Uri source) throws IOException {
        if (!"content".equals(source.getScheme()) || "app.droppin.images".equals(source.getAuthority()))
            throw new IOException();
        File dir = c.getCacheDir();
        File[] old = dir.listFiles();
        if (old != null) for (File f : old)
            if (System.currentTimeMillis() - f.lastModified() > 86400000L) f.delete();
        File tmp = File.createTempFile("image", ".tmp", dir);
        try {
            try (InputStream in = c.getContentResolver().openInputStream(source);
                 OutputStream out = new FileOutputStream(tmp)) {
                if (in == null) throw new IOException();
                byte[] buf = new byte[32768];
                int total = 0, n;
                while ((n = in.read(buf)) != -1) {
                    if ((total += n) > 50*1024*1024) throw new IOException();
                    out.write(buf, 0, n);
                }
            }
            BitmapFactory.Options bounds = new BitmapFactory.Options();
            bounds.inJustDecodeBounds = true;
            BitmapFactory.decodeFile(tmp.getPath(), bounds);
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0 || bounds.outMimeType == null)
                throw new IOException();
            String ext = MimeTypeMap.getSingleton().getExtensionFromMimeType(bounds.outMimeType);
            if (ext == null) throw new IOException();
            Uri result = Uri.parse("content://app.droppin.images/" + UUID.randomUUID() + "." + ext);
            if (!tmp.renameTo(file(c, result))) throw new IOException();
            return result;
        } finally { tmp.delete(); }
    }

    static Bitmap preview(Context c, Uri uri) {
        String path = file(c, uri).getPath();
        BitmapFactory.Options o = new BitmapFactory.Options();
        o.inJustDecodeBounds = true;
        BitmapFactory.decodeFile(path, o);
        o.inSampleSize = 1;
        while (Math.max(o.outWidth, o.outHeight) / o.inSampleSize > 512) o.inSampleSize *= 2;
        o.inJustDecodeBounds = false;
        return BitmapFactory.decodeFile(path, o);
    }

    public boolean onCreate() { return true; }
    public String getType(Uri uri) {
        return MimeTypeMap.getSingleton().getMimeTypeFromExtension(MimeTypeMap.getFileExtensionFromUrl(uri.toString()));
    }
    public ParcelFileDescriptor openFile(Uri uri, String mode) throws FileNotFoundException {
        if (!"r".equals(mode)) throw new FileNotFoundException();
        return ParcelFileDescriptor.open(file(getContext(), uri), ParcelFileDescriptor.MODE_READ_ONLY);
    }
    public Cursor query(Uri uri, String[] cols, String s, String[] args, String order) {
        File f = file(getContext(), uri);
        if (cols == null) cols = new String[]{OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE};
        MatrixCursor cursor = new MatrixCursor(cols);
        MatrixCursor.RowBuilder row = cursor.newRow();
        for (String col : cols) {
            if (OpenableColumns.DISPLAY_NAME.equals(col)) row.add(f.getName());
            else if (OpenableColumns.SIZE.equals(col)) row.add(f.length());
            else if ("mime_type".equals(col)) row.add(getType(uri));
            else row.add(null);
        }
        return cursor;
    }
    public Uri insert(Uri u, ContentValues v) { throw new UnsupportedOperationException(); }
    public int update(Uri u, ContentValues v, String s, String[] a) { return 0; }
    public int delete(Uri u, String s, String[] a) { return 0; }
}
