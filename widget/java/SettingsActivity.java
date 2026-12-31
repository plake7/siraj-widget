package com.siraj.app;

import android.app.Activity;
import android.content.SharedPreferences;
import android.os.Build;
import android.os.Bundle;
import android.view.View;
import android.widget.CheckBox;
import android.widget.LinearLayout;
import android.widget.TextView;

public class SettingsActivity extends Activity {
    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        final SharedPreferences sp = getSharedPreferences("siraj", 0);
        LinearLayout l = new LinearLayout(this);
        l.setOrientation(LinearLayout.VERTICAL);
        l.setPadding(48, 64, 48, 48);
        l.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        TextView t = new TextView(this);
        t.setText("اذان در ابتدای وقت اول");
        t.setTextSize(20);
        t.setPadding(0, 0, 0, 32);
        l.addView(t);
        for (int i = 0; i < 5; i++) {
            final int k = i;
            CheckBox cb = new CheckBox(this);
            cb.setText(AlertReceiver.NM[i]);
            cb.setTextSize(18);
            cb.setChecked(sp.getBoolean("azan" + i, false));
            cb.setOnCheckedChangeListener((v, c) -> sp.edit().putBoolean("azan" + k, c).apply());
            l.addView(cb);
        }
        setContentView(l);
        if (Build.VERSION.SDK_INT >= 33) {
            requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"}, 1);
        }
        AlertReceiver.schedule(this);
    }
}
