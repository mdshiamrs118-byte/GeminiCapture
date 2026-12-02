package com.geminicapture.rs118;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;

/** Event: Gemini CHAT reply captured. Popup/Prompt subclasses override channel() and title(). */
public class EventConfigActivity extends Activity {
    private EditText contains;
    private CheckBox regex;

    String channel() { return Store.CHAT; }
    String title() { return "Gemini Chat Reply Captured"; }

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        setTitle(title());
        int pad = (int) (16 * getResources().getDisplayMetrics().density);
        LinearLayout l = new LinearLayout(this);
        l.setOrientation(LinearLayout.VERTICAL);
        l.setPadding(pad, pad, pad, pad);

        TextView tv = new TextView(this);
        tv.setText("Fires whenever a " + TaskerBridge.label(channel())
                + " is captured.\n\nOnly fire if text matches (optional, blank = always):");
        contains = new EditText(this);
        contains.setSingleLine(true);
        regex = new CheckBox(this);
        regex.setText("Treat as regular expression");
        Bundle old = getIntent().getBundleExtra(TaskerBridge.EXTRA_BUNDLE);
        if (old != null) {
            contains.setText(old.getString("contains", ""));
            regex.setChecked(old.getBoolean("regex", false));
        }

        TextView vars = new TextView(this);
        vars.setPadding(0, pad, 0, pad);
        String ch = channel();
        vars.setText("Variables: %gemini_" + ch + "_text, %gemini_" + ch + "_plain, %gemini_" + ch + "_time");
        Button save = new Button(this);
        save.setText("Save");
        save.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { saveAndFinish(); }
        });

        l.addView(tv); l.addView(contains); l.addView(regex); l.addView(vars); l.addView(save);
        setContentView(l);
    }

    private void saveAndFinish() {
        String c = contains.getText().toString().trim();
        Bundle cfg = new Bundle();
        cfg.putString("contains", c);
        cfg.putBoolean("regex", regex.isChecked());
        cfg.putString("channel", channel());
        Intent r = new Intent();
        r.putExtra(TaskerBridge.EXTRA_BUNDLE, cfg);
        r.putExtra(TaskerBridge.EXTRA_BLURB, c.isEmpty()
                ? "Any " + TaskerBridge.label(channel())
                : (regex.isChecked() ? "Regex: " : "Contains: ") + c);
        r.putExtra(TaskerBridge.RELEVANT, TaskerBridge.relevantVars(channel()));
        setResult(RESULT_OK, r);
        finish();
    }

    @Override
    public void onBackPressed() { saveAndFinish(); }
}
