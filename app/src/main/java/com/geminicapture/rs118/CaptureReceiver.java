package com.geminicapture.rs118;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/** Receives text (and heartbeats) from the LSPosed hook running inside Google/Gemini. */
public class CaptureReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(final Context c, Intent i) {
        if ("stats".equals(i.getStringExtra("kind"))) {
            Store.putStat(c, i.getStringExtra("proc"), i.getStringExtra("info"));
            return;
        }
        final String t = i.getStringExtra("text");
        if (t == null || t.isEmpty() || !Prefs.lsposed(c)) return;
        String s0 = i.getStringExtra("source");
        final String s = s0 == null ? "" : s0;
        final String ch = Store.channelFor(s);
        final PendingResult pr = goAsync();
        Pipeline.EX.execute(new Runnable() {
            @Override public void run() {
                try { Pipeline.deliver(c.getApplicationContext(), ch, t, s, "lsposed"); }
                finally { pr.finish(); }
            }
        });
    }
}
