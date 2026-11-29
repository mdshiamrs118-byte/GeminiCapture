package com.geminicapture.rs118;

import android.app.Activity;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/** Tasker action: returns the last captured text as variables. */
public class FireReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context c, Intent i) {
        if (!isOrderedBroadcast()) return;
        setResultCode(Activity.RESULT_OK);
        setResultExtras(Store.resultExtras(c));
    }
}
