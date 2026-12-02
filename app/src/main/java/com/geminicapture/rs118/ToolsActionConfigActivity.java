package com.geminicapture.rs118;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.Spinner;
import android.widget.TextView;

/** Action: Send prompt to Gemini / Copy last text / Clear last text. */
public class ToolsActionConfigActivity extends Activity {
    static final String[] OPS = {"send", "copy", "clear"};
    static final String[] OP_LABELS = {"Send prompt to Gemini", "Copy last text to clipboard", "Clear last text"};
    static final String[] CHS = {Store.CHAT, Store.POPUP, Store.PROMPT};
    static final String[] CH_LABELS = {"Chat reply", "Popup reply", "Prompt"};

    private Spinner op, ch;
    private EditText prompt;

    private TextView label(String t, int pad) {
        TextView v = new TextView(this);
        v.setText(t);
        v.setPadding(0, pad, 0, 0);
        return v;
    }

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        setTitle("Gemini Capture Tools");
        int pad = (int) (16 * getResources().getDisplayMetrics().density);
        LinearLayout l = new LinearLayout(this);
        l.setOrientation(LinearLayout.VERTICAL);
        l.setPadding(pad, pad, pad, pad);

        op = new Spinner(this);
        op.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, OP_LABELS));
        ch = new Spinner(this);
        ch.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, CH_LABELS));
        prompt = new EditText(this);
        prompt.setHint("Prompt text (variables like %var work)");

        Bundle old = getIntent().getBundleExtra(TaskerBridge.EXTRA_BUNDLE);
        if (old != null) {
            op.setSelection(indexOf(OPS, old.getString("op", "send")));
            ch.setSelection(indexOf(CHS, old.getString("channel", Store.CHAT)));
            prompt.setText(old.getString("prompt", ""));
        }

        TextView note = label("Send prompt types into the Gemini input that is currently open (chat or popup) and "
                + "presses send. Open Gemini first, for example with Tasker's Launch App action and a short Wait.", pad);
        Button save = new Button(this);
        save.setText("Save");
        save.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { saveAndFinish(); }
        });

        l.addView(label("Action", 0)); l.addView(op);
        l.addView(label("Prompt (for Send prompt)", pad)); l.addView(prompt);
        l.addView(label("Channel (for Copy / Clear)", pad)); l.addView(ch);
        l.addView(note); l.addView(save);
        setContentView(l);
    }

    private static int indexOf(String[] a, String v) {
        for (int i = 0; i < a.length; i++) if (a[i].equals(v)) return i;
        return 0;
    }

    private void saveAndFinish() {
        String o = OPS[op.getSelectedItemPosition()];
        String c = CHS[ch.getSelectedItemPosition()];
        String p = prompt.getText().toString();
        Bundle cfg = new Bundle();
        cfg.putString("op", o);
        cfg.putString("channel", c);
        cfg.putString("prompt", p);
        cfg.putString(TaskerBridge.REPLACE_KEYS, "prompt");
        Intent r = new Intent();
        r.putExtra(TaskerBridge.EXTRA_BUNDLE, cfg);
        String blurb = OP_LABELS[op.getSelectedItemPosition()]
                + ("send".equals(o) ? ": " + p : " (" + CH_LABELS[ch.getSelectedItemPosition()] + ")");
        r.putExtra(TaskerBridge.EXTRA_BLURB, blurb);
        setResult(RESULT_OK, r);
        finish();
    }

    @Override
    public void onBackPressed() { saveAndFinish(); }
}
