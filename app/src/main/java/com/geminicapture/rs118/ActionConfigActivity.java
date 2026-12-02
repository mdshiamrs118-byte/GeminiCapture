package com.geminicapture.rs118;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.widget.Toast;

/** Action: get last Gemini CHAT reply. Popup/Prompt subclasses override channel(). */
public class ActionConfigActivity extends Activity {
    String channel() { return Store.CHAT; }

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        String ch = channel();
        Bundle cfg = new Bundle();
        cfg.putString("op", "get");
        cfg.putString("channel", ch);
        Intent r = new Intent();
        r.putExtra(TaskerBridge.EXTRA_BUNDLE, cfg);
        r.putExtra(TaskerBridge.EXTRA_BLURB, "Sets %gemini_" + ch + "_text / _plain / _time");
        r.putExtra(TaskerBridge.RELEVANT, TaskerBridge.relevantVars(ch));
        setResult(RESULT_OK, r);
        Toast.makeText(this, "Sets %gemini_" + ch + "_text / _plain / _time", Toast.LENGTH_SHORT).show();
        finish();
    }
}
