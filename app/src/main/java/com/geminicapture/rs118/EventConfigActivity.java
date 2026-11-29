package com.geminicapture.rs118;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;

public class EventConfigActivity extends Activity {
    private EditText contains;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        setTitle("Gemini Text Captured");
        int pad = (int) (16 * getResources().getDisplayMetrics().density);
        LinearLayout l = new LinearLayout(this);
        l.setOrientation(LinearLayout.VERTICAL);
        l.setPadding(pad, pad, pad, pad);

        TextView tv = new TextView(this);
        tv.setText("Fires whenever a Gemini reply is captured.\n\nOnly fire if text contains (optional, blank = always):");
        contains = new EditText(this);
        contains.setSingleLine(true);
        Bundle old = getIntent().getBundleExtra(TaskerBridge.EXTRA_BUNDLE);
        if (old != null) contains.setText(old.getString("contains", ""));

        TextView vars = new TextView(this);
        vars.setPadding(0, pad, 0, pad);
        vars.setText("Variables: %gemini_text, %gemini_source, %gemini_time");
        Button save = new Button(this);
        save.setText("Save");
        save.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { saveAndFinish(); }
        });

        l.addView(tv); l.addView(contains); l.addView(vars); l.addView(save);
        setContentView(l);
    }

    private void saveAndFinish() {
        String c = contains.getText().toString().trim();
        Bundle cfg = new Bundle();
        cfg.putString("contains", c);
        Intent r = new Intent();
        r.putExtra(TaskerBridge.EXTRA_BUNDLE, cfg);
        r.putExtra(TaskerBridge.EXTRA_BLURB, c.isEmpty() ? "Any Gemini reply" : "Reply contains: " + c);
        r.putExtra(TaskerBridge.RELEVANT, TaskerBridge.RELEVANT_VARS);
        setResult(RESULT_OK, r);
        finish();
    }

    @Override
    public void onBackPressed() { saveAndFinish(); }
}
