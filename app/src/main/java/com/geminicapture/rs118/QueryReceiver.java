package com.geminicapture.rs118;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;

import java.util.Locale;
import java.util.regex.Pattern;

/** Tasker asks "is this event true right now?" -> 16 satisfied / 17 unsatisfied. */
public class QueryReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context c, Intent i) {
        if (!isOrderedBroadcast()) return;
        Bundle cfg = i.getBundleExtra(TaskerBridge.EXTRA_BUNDLE);
        String ch = cfg == null ? Store.CHAT : cfg.getString("channel", Store.CHAT);
        String filter = cfg == null ? "" : cfg.getString("contains", "");
        boolean regex = cfg != null && cfg.getBoolean("regex", false);
        String text = Store.text(c, ch);
        boolean fresh = System.currentTimeMillis() - Store.ts(c, ch) < 5000;
        if (fresh && matches(filter, regex, text)) {
            setResultCode(16);
            setResultExtras(Store.resultExtras(c, ch));
        } else {
            setResultCode(17);
        }
    }

    static boolean matches(String filter, boolean regex, String text) {
        if (filter.isEmpty()) return true;
        if (!regex) return text.toLowerCase(Locale.ROOT).contains(filter.toLowerCase(Locale.ROOT));
        try {
            return Pattern.compile(filter, Pattern.CASE_INSENSITIVE | Pattern.DOTALL).matcher(text).find();
        } catch (Exception e) { return false; }
    }
}
