package com.geminicapture.rs118;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;

import java.util.Locale;

/** Tasker asks "is this event true right now?" -> 16 satisfied / 17 unsatisfied. */
public class QueryReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context c, Intent i) {
        if (!isOrderedBroadcast()) return;
        Bundle cfg = i.getBundleExtra(TaskerBridge.EXTRA_BUNDLE);
        String ch = cfg == null ? Store.CHAT : cfg.getString("channel", Store.CHAT);
        String contains = cfg == null ? "" : cfg.getString("contains", "");
        String text = Store.text(c, ch);
        boolean fresh = System.currentTimeMillis() - Store.ts(c, ch) < 5000;
        boolean match = contains.isEmpty()
                || text.toLowerCase(Locale.ROOT).contains(contains.toLowerCase(Locale.ROOT));
        if (fresh && match) {
            setResultCode(16);
            setResultExtras(Store.resultExtras(c, ch));
        } else {
            setResultCode(17);
        }
    }
}
