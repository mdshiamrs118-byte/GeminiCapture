package com.geminicapture.rs118;

import android.app.Activity;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.text.DateFormat;
import java.util.Date;

public class MainActivity extends Activity {
    /** Replaced with "true" by the Xposed hook when the module is active. */
    public static boolean isModuleActive() { return false; }

    private TextView status;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        int pad = (int) (16 * getResources().getDisplayMetrics().density);
        LinearLayout l = new LinearLayout(this);
        l.setOrientation(LinearLayout.VERTICAL);
        l.setPadding(pad, pad, pad, pad);

        status = new TextView(this);
        status.setTextIsSelectable(true);

        Button test = new Button(this);
        test.setText("Send test capture to Tasker");
        test.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                Store.save(MainActivity.this, "This is a test capture from Gemini Capture, long enough to pass filters.", "test");
                TaskerBridge.fireEvent(MainActivity.this);
                refresh();
            }
        });
        Button refresh = new Button(this);
        refresh.setText("Refresh");
        refresh.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { refresh(); }
        });

        l.addView(status); l.addView(test); l.addView(refresh);
        ScrollView sv = new ScrollView(this);
        sv.addView(l);
        setContentView(sv);
    }

    @Override protected void onResume() { super.onResume(); refresh(); }

    private void refresh() {
        long ts = Store.ts(this);
        String when = ts == 0 ? "never" : DateFormat.getDateTimeInstance().format(new Date(ts));
        status.setText("Module: " + (isModuleActive()
                ? "ACTIVE"
                : "not active (enable in LSPosed, tick Google + Gemini, force-stop them)")
                + "\n\nCaptures received: " + Store.count(this)
                + "\nLast capture: " + when
                + "\nSource: " + Store.src(this)
                + "\n\nHooked processes:\n"
                + (Store.stats(this).isEmpty()
                    ? "(none yet: hook not loaded in Google/Gemini, or it cannot reach this app)\n"
                    : Store.stats(this))
                + "\nLast text:\n" + Store.text(this));
    }
}
