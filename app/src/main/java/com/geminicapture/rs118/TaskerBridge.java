package com.geminicapture.rs118;

import android.content.Context;
import android.content.Intent;

final class TaskerBridge {
    static final String VARS = "net.dinglisch.android.tasker.extras.VARIABLES";
    static final String RELEVANT = "net.dinglisch.android.tasker.RELEVANT_VARIABLES";
    static final String EXTRA_BUNDLE = "com.twofortyfouram.locale.intent.extra.BUNDLE";
    static final String EXTRA_BLURB = "com.twofortyfouram.locale.intent.extra.BLURB";
    static final String EXTRA_ACTIVITY = "com.twofortyfouram.locale.intent.extra.ACTIVITY";
    static final String REQUEST_QUERY = "com.twofortyfouram.locale.intent.action.REQUEST_QUERY";
    static final String[] TASKER_PKGS = {"net.dinglisch.android.taskerm", "net.dinglisch.android.tasker"};

    static final String[] RELEVANT_VARS = {
            "%gemini_text\nCaptured text\nThe text Gemini replied with",
            "%gemini_source\nSource app\nPackage the text was captured from",
            "%gemini_time\nCapture time\nEpoch milliseconds of the capture"
    };

    /** Ask Tasker to re-query our event plugin (this is what triggers profiles). */
    static void fireEvent(Context c) {
        for (String pkg : TASKER_PKGS) {
            Intent i = new Intent(REQUEST_QUERY);
            i.setPackage(pkg);
            i.putExtra(EXTRA_ACTIVITY, EventConfigActivity.class.getName());
            c.sendBroadcast(i);
        }
        // Fallback for Tasker's "Intent Received" event: Action com.geminicapture.rs118.TEXT_CAPTURED, %text, %source
        Intent plain = new Intent("com.geminicapture.rs118.TEXT_CAPTURED");
        plain.putExtra("text", Store.text(c));
        plain.putExtra("source", Store.src(c));
        c.sendBroadcast(plain);
    }
}
