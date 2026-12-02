package com.geminicapture.rs118;

import android.app.Activity;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.text.InputType;
import android.view.View;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.util.LinkedHashMap;
import java.util.Map;

public class SettingsActivity extends Activity {
    private final Map<String, View> fields = new LinkedHashMap<>();
    private LinearLayout l;
    private int pad;

    private void head(String t) {
        TextView v = new TextView(this);
        v.setText(t);
        v.setTextSize(18);
        v.setPadding(0, pad, 0, pad / 2);
        l.addView(v);
    }

    private void cb(String key, String label, boolean def) {
        CheckBox c = new CheckBox(this);
        c.setText(label);
        c.setChecked(Prefs.sp(this).getBoolean(key, def));
        fields.put(key, c);
        l.addView(c);
    }

    private void et(String key, String label, String def, int type, boolean multi) {
        TextView t = new TextView(this);
        t.setText(label);
        t.setPadding(0, pad / 2, 0, 0);
        EditText e = new EditText(this);
        e.setInputType(type | (multi ? InputType.TYPE_TEXT_FLAG_MULTI_LINE : 0));
        if (!multi) e.setSingleLine(true);
        e.setText(Prefs.sp(this).getString(key, def));
        fields.put(key, e);
        l.addView(t);
        l.addView(e);
    }

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        setTitle("Settings");
        pad = (int) (16 * getResources().getDisplayMetrics().density);
        l = new LinearLayout(this);
        l.setOrientation(LinearLayout.VERTICAL);
        l.setPadding(pad, pad, pad, pad);
        int txt = InputType.TYPE_CLASS_TEXT, num = InputType.TYPE_CLASS_NUMBER;

        head("Capture sources");
        cb("lsposed", "Use LSPosed hook (module must be enabled for Google and Gemini)", true);
        cb("a11y", "Use accessibility service", true);
        cb("promptDetect", "Detect prompts you send (accessibility only)", true);

        head("Reply capture");
        et("minLen", "Minimum reply length (characters)", "30", num, false);
        et("settleMs", "Reply is finished after this many ms without change (accessibility only)", "1800", num, false);
        cb("chatAll", "Chat: use all text on screen instead of the last text block", false);
        cb("popupAll", "Popup: use all text on screen instead of the last text block", true);
        et("stopWords", "Stop-button words, comma separated (reply still generating)", "stop", txt, false);
        et("ignore", "Ignore texts containing (one per line)", Prefs.DEFAULT_IGNORE, txt, true);

        head("History");
        et("historyMax", "Captures to keep", "500", num, false);

        head("Forwarding (replies only)");
        et("webhook", "Webhook URL (POST JSON)", "", txt | InputType.TYPE_TEXT_VARIATION_URI, false);
        et("tgToken", "Telegram bot token", "", txt, false);
        et("tgChat", "Telegram chat id", "", txt, false);
        cb("forwardPlain", "Forward plain text (strip markdown)", false);

        ScrollView sv = new ScrollView(this);
        sv.addView(l);
        setContentView(sv);
    }

    @Override
    protected void onPause() {
        super.onPause();
        SharedPreferences.Editor ed = Prefs.sp(this).edit();
        for (Map.Entry<String, View> e : fields.entrySet()) {
            View v = e.getValue();
            if (v instanceof CheckBox) ed.putBoolean(e.getKey(), ((CheckBox) v).isChecked());
            else ed.putString(e.getKey(), ((EditText) v).getText().toString());
        }
        ed.apply();
    }
}
