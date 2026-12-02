package com.geminicapture.rs118;

import android.app.Activity;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.Toast;

import java.text.DateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

public class HistoryActivity extends Activity {
    private EditText q;
    private ListView lv;
    private List<String[]> rows = new ArrayList<>();

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        setTitle("Capture history");
        int pad = (int) (12 * getResources().getDisplayMetrics().density);
        LinearLayout l = new LinearLayout(this);
        l.setOrientation(LinearLayout.VERTICAL);
        l.setPadding(pad, pad, pad, pad);

        q = new EditText(this);
        q.setHint("Search");
        q.setSingleLine(true);
        q.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int a, int b2, int c) { }
            @Override public void onTextChanged(CharSequence s, int a, int b2, int c) { reload(); }
            @Override public void afterTextChanged(Editable s) { }
        });
        Button clear = new Button(this);
        clear.setText("Clear history");
        clear.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { History.clearAll(HistoryActivity.this); reload(); }
        });
        lv = new ListView(this);
        lv.setOnItemClickListener(new AdapterView.OnItemClickListener() {
            @Override public void onItemClick(AdapterView<?> p, View v, int pos, long id) {
                ClipboardManager cm = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
                cm.setPrimaryClip(ClipData.newPlainText("gemini", rows.get(pos)[4]));
                Toast.makeText(HistoryActivity.this, "Copied", Toast.LENGTH_SHORT).show();
            }
        });
        lv.setOnItemLongClickListener(new AdapterView.OnItemLongClickListener() {
            @Override public boolean onItemLongClick(AdapterView<?> p, View v, int pos, long id) {
                Intent s = new Intent(Intent.ACTION_SEND);
                s.setType("text/plain");
                s.putExtra(Intent.EXTRA_TEXT, rows.get(pos)[4]);
                startActivity(Intent.createChooser(s, "Share"));
                return true;
            }
        });
        l.addView(q);
        l.addView(clear);
        l.addView(lv, new LinearLayout.LayoutParams(-1, 0, 1f));
        setContentView(l);
        reload();
    }

    private void reload() {
        rows = History.query(this, q.getText().toString());
        List<String> lines = new ArrayList<>();
        for (String[] r : rows) {
            String txt = r[4].length() > 160 ? r[4].substring(0, 160) + "..." : r[4];
            lines.add(DateFormat.getDateTimeInstance().format(new Date(Long.parseLong(r[0])))
                    + "  [" + r[1] + " / " + r[3] + "]\n" + txt);
        }
        lv.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_list_item_1, lines));
    }
}
