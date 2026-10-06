package com.keraster.alarmybridge;

import android.app.Activity;
import android.graphics.Color;
import android.view.View;
import android.widget.*;

public final class Ui {
    public static LinearLayout page(Activity a, boolean watch) {
        ScrollView scroll = new ScrollView(a);
        scroll.setFillViewport(true); scroll.setBackgroundColor(Color.rgb(13, 20, 29));
        LinearLayout box = new LinearLayout(a); box.setOrientation(LinearLayout.VERTICAL);
        box.setFocusableInTouchMode(true); box.requestFocus();
        int p = (int)(a.getResources().getDisplayMetrics().density * (watch ? 28 : 24));
        box.setPadding(p, p, p, p); scroll.addView(box); a.setContentView(scroll); return box;
    }
    public static TextView text(Activity a, LinearLayout box, String s, int size) {
        TextView t = new TextView(a); t.setText(s); t.setTextSize(size); t.setTextColor(Color.WHITE);
        t.setPadding(0, 10, 0, 14); box.addView(t); return t;
    }
    public static void button(Activity a, LinearLayout box, String s, View.OnClickListener action) {
        Button b = new Button(a); b.setAllCaps(false); b.setText(s); b.setOnClickListener(action); box.addView(b);
    }
}
