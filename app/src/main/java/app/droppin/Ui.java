package app.droppin;

import android.content.Context;
import android.graphics.drawable.GradientDrawable;
import android.widget.*;

class Ui {
    static final int INK = 0xff143f39, MINT = 0xffb6f5ae, PAPER = 0xfff6f8f2;
    static int dp(Context c, int n) { return Math.round(n*c.getResources().getDisplayMetrics().density); }
    static GradientDrawable shape(Context c, int color, int radius) {
        GradientDrawable bg = new GradientDrawable();
        bg.setCornerRadius(dp(c,radius));
        bg.setColor(color);
        return bg;
    }
    static Button button(Context c, String title, int color, int bg, Runnable action) {
        Button b = new Button(c);
        b.setText(title);
        b.setAllCaps(false);
        b.setTextColor(color);
        b.setBackground(shape(c,bg,16));
        b.setOnClickListener(v -> action.run());
        return b;
    }
}
