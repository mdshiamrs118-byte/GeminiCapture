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

    private Button button(String label, View.OnClickListener l) {
        Button b = new Button(this);
        b.setText(label);
        b.setOnClickListener(l);
        return b;
    }

    private View.OnClickListener test(final String ch) {
        return new View.OnClickListener() {
            @Override public void onClick(View v) {
                Store.save(MainActivity.this, ch,
                        "This is a test " + ch + " capture from Gemini Capture, long enough to pass filters.", "test");
                TaskerBridge.fireEvent(MainActivity.this, ch);
                refresh();
            }
        };
    }

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        int pad = (int) (16 * getResources().getDisplayMetrics().density);
        LinearLayout l = new LinearLayout(this);
        l.setOrientation(LinearLayout.VERTICAL);
        l.setPadding(pad, pad, pad, pad);

        status = new TextView(this);
        status.setTextIsSelectable(true);

        l.addView(status);
        l.addView(button("Send test CHAT capture", test(Store.CHAT)));
        l.addView(button("Send test POPUP capture", test(Store.POPUP)));
        l.addView(button("Refresh", new View.OnClickListener() {
            @Override public void onClick(View v) { refresh(); }
        }));
        ScrollView sv = new ScrollView(this);
        sv.addView(l);
        setContentView(sv);
    }

    @Override protected void onResume() { super.onResume(); refresh(); }

    private String block(String title, String ch) {
        long ts = Store.ts(this, ch);
        String when = ts == 0 ? "never" : DateFormat.getDateTimeInstance().format(new Date(ts));
        return title + "\nCaptures: " + Store.count(this, ch) + "   Last: " + when
                + "\nSource: " + Store.src(this, ch) + "\nText: " + Store.text(this, ch) + "\n\n";
    }

    private void refresh() {
        String hooked = Store.stats(this);
        status.setText("Module: " + (isModuleActive()
                ? "ACTIVE"
                : "not active (enable in LSPosed, tick Google + Gemini, force-stop them)")
                + "\n\n" + block("GEMINI APP CHAT", Store.CHAT)
                + block("POPUP ASSISTANT (Google app)", Store.POPUP)
                + "Hooked processes:\n"
                + (hooked.isEmpty() ? "(none yet: hook not loaded in Google/Gemini, or it cannot reach this app)\n" : hooked));
    }
}
