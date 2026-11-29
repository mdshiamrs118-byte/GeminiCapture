package com.geminicapture.rs118;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

public class CaptureReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context c, Intent i) {
        String t = i.getStringExtra("text");
        if (t == null || t.isEmpty()) return;
        String s = i.getStringExtra("source");
        Store.save(c, t, s == null ? "" : s);
        TaskerBridge.fireEvent(c);
    }
}
