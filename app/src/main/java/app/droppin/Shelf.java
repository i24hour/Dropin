package app.droppin;

import android.app.*;
import android.content.*;
import android.graphics.*;
import android.net.Uri;
import android.os.*;
import android.view.*;
import android.widget.*;
import static app.droppin.Ui.*;

public class Shelf extends Service {
    private WindowManager windows;
    private LinearLayout panel;
    private final Handler timer = new Handler(Looper.getMainLooper());
    private static final String CHANNEL = "floating";

    public IBinder onBind(Intent i) { return null; }
    public void onCreate() {
        super.onCreate();
        windows = getSystemService(WindowManager.class);
        getSystemService(NotificationManager.class).createNotificationChannel(
                new NotificationChannel(CHANNEL,"Floating photo",NotificationManager.IMPORTANCE_LOW));
    }
    public int onStartCommand(Intent intent,int flags,int id) {
        if (intent == null || intent.getData() == null) {
            stopSelf();
            return START_NOT_STICKY;
        }
        PendingIntent close = PendingIntent.getService(this,0,new Intent(this,Shelf.class),PendingIntent.FLAG_IMMUTABLE);
        startForeground(1,new Notification.Builder(this,CHANNEL)
                .setSmallIcon(android.R.drawable.ic_menu_gallery)
                .setContentTitle("DropPin is showing a photo")
                .setContentText("Tap to dismiss").setContentIntent(close).setOngoing(true).build());
        clear();
        try {
            show(intent.getData());
            timer.postDelayed(() -> stopSelf(id),600000);
        } catch (RuntimeException e) {
            toast("Couldn’t show photo. Check display over other apps permission.");
            stopSelf();
        }
        return START_NOT_STICKY;
    }
    private void toast(String msg) { Toast.makeText(this,msg,Toast.LENGTH_SHORT).show(); }
    private void show(Uri image) {
        Bitmap bitmap = Images.preview(this,image);
        if (bitmap == null) throw new IllegalArgumentException();
        panel = new LinearLayout(this);
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setBackground(shape(this,INK,20));
        int gap = dp(this,6);
        panel.setPadding(gap,gap,gap,gap);
        WindowManager.LayoutParams p = new WindowManager.LayoutParams(
                dp(this,120),-2,WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE | WindowManager.LayoutParams.FLAG_SECURE,
                PixelFormat.TRANSLUCENT);
        p.gravity = Gravity.TOP | Gravity.RIGHT;
        p.x = dp(this,12);
        p.y = dp(this,116);
        LinearLayout header = new LinearLayout(this);
        panel.addView(header);
        TextView handle = new TextView(this);
        handle.setText("⠿ Move");
        handle.setGravity(Gravity.CENTER);
        handle.setTextColor(Color.WHITE);
        handle.setOnTouchListener(new View.OnTouchListener() {
            float x,y;
            public boolean onTouch(View v, MotionEvent event) {
                if (event.getActionMasked() == MotionEvent.ACTION_DOWN) {
                    x = event.getRawX()+p.x;
                    y = event.getRawY()-p.y;
                } else if (event.getActionMasked() == MotionEvent.ACTION_MOVE) {
                    p.x = Math.max(0,Math.round(x-event.getRawX()));
                    p.y = Math.max(0,Math.round(event.getRawY()-y));
                    windows.updateViewLayout(panel,p);
                }
                return true;
            }
        });
        header.addView(handle,new LinearLayout.LayoutParams(0,dp(this,46),1));
        Button close = button(this,"×",Color.WHITE,INK,this::stopSelf);
        close.setContentDescription("Dismiss photo");
        close.setTextSize(24);
        header.addView(close,dp(this,44),dp(this,46));
        ImageView photo = new ImageView(this);
        photo.setImageBitmap(bitmap);
        photo.setBackground(shape(this,0xff28564d,10));
        photo.setClipToOutline(true);
        photo.setContentDescription("Hold and drag photo");
        ClipData clip = ClipData.newUri(getContentResolver(),"Photo",image);
        photo.setOnClickListener(v -> toast("Hold the photo, then drag it"));
        photo.setOnLongClickListener(v -> {
            try {
                if (v.startDragAndDrop(clip,new View.DragShadowBuilder(v),null,
                        View.DRAG_FLAG_GLOBAL | View.DRAG_FLAG_GLOBAL_URI_READ)) return true;
            } catch (RuntimeException ignored) {}
            toast("Drag unavailable. Tap Share.");
            return true;
        });
        photo.setOnDragListener((v,event) -> {
            if (event.getAction() == DragEvent.ACTION_DRAG_ENDED) {
                if (event.getResult()) stopSelf();
                else toast("Drop wasn’t accepted. Try Share.");
            }
            return event.getAction() != DragEvent.ACTION_DROP;
        });
        panel.addView(photo,-1,dp(this,112));
        Button share = button(this,"Share",INK,MINT,() -> {
            Intent send = new Intent(Intent.ACTION_SEND).setType(getContentResolver().getType(image))
                    .putExtra(Intent.EXTRA_STREAM,image).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            send.setClipData(clip);
            Intent chooser = Intent.createChooser(send,"Share photo").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            chooser.putExtra(Intent.EXTRA_EXCLUDE_COMPONENTS,new ComponentName[]{new ComponentName(this,Main.class)});
            try { startActivity(chooser); }
            catch (RuntimeException e) { toast("Sharing unavailable"); }
        });
        LinearLayout.LayoutParams bottom = new LinearLayout.LayoutParams(-1,dp(this,46));
        bottom.topMargin = gap;
        panel.addView(share,bottom);
        windows.addView(panel,p);
    }
    private void clear() {
        timer.removeCallbacksAndMessages(null);
        if (panel != null && panel.isAttachedToWindow()) windows.removeView(panel);
        panel = null;
    }
    public void onDestroy() { clear(); super.onDestroy(); }
}
