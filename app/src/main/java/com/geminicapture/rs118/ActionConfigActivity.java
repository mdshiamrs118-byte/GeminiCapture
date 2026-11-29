package com.geminicapture.rs118;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.widget.Toast;

public class ActionConfigActivity extends Activity {
    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        Bundle cfg = new Bundle();
        cfg.putInt("v", 1);
        Intent r = new Intent();
        r.putExtra(TaskerBridge.EXTRA_BUNDLE, cfg);
        r.putExtra(TaskerBridge.EXTRA_BLURB, "Sets %gemini_text, %gemini_source, %gemini_time");
        r.putExtra(TaskerBridge.RELEVANT, TaskerBridge.RELEVANT_VARS);
        setResult(RESULT_OK, r);
        Toast.makeText(this, "Sets %gemini_text / %gemini_source / %gemini_time", Toast.LENGTH_SHORT).show();
        finish();
    }
}
