package com.geminicapture.rs118;

import android.app.Activity;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;

/** Tasker action: returns the last captured text of the chosen channel as variables. */
public class FireReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context c, Intent i) {
        if (!isOrderedBroadcast()) return;
        Bundle cfg = i.getBundleExtra(TaskerBridge.EXTRA_BUNDLE);
        String ch = cfg == null ? Store.CHAT : cfg.getString("channel", Store.CHAT);
        setResultCode(Activity.RESULT_OK);
        setResultExtras(Store.resultExtras(c, ch));
    }
}
