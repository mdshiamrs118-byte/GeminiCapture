package com.geminicapture.rs118;

import android.content.Context;
import android.content.Intent;

final class TaskerBridge {
    static final String VARS = "net.dinglisch.android.tasker.extras.VARIABLES";
    static final String RELEVANT = "net.dinglisch.android.tasker.RELEVANT_VARIABLES";
    static final String REPLACE_KEYS = "net.dinglisch.android.tasker.extras.VARIABLE_REPLACE_KEYS";
    static final String EXTRA_BUNDLE = "com.twofortyfouram.locale.intent.extra.BUNDLE";
    static final String EXTRA_BLURB = "com.twofortyfouram.locale.intent.extra.BLURB";
    static final String EXTRA_ACTIVITY = "com.twofortyfouram.locale.intent.extra.ACTIVITY";
    static final String REQUEST_QUERY = "com.twofortyfouram.locale.intent.action.REQUEST_QUERY";
    static final String[] TASKER_PKGS = {"net.dinglisch.android.taskerm", "net.dinglisch.android.tasker"};

    static String label(String ch) {
        if (Store.CHAT.equals(ch)) return "chat reply";
        if (Store.POPUP.equals(ch)) return "popup reply";
        return "prompt";
    }

    static String[] relevantVars(String ch) {
        return new String[]{
                "%gemini_" + ch + "_text\nGemini " + label(ch) + "\nThe captured text",
                "%gemini_" + ch + "_plain\nGemini " + label(ch) + " (plain)\nThe text with markdown stripped",
                "%gemini_" + ch + "_time\nCapture time\nEpoch milliseconds of the capture"
        };
    }

    static String eventActivity(String ch) {
        if (Store.CHAT.equals(ch)) return EventConfigActivity.class.getName();
        if (Store.POPUP.equals(ch)) return PopupEventConfigActivity.class.getName();
        return PromptEventConfigActivity.class.getName();
    }

    /** Ask Tasker to re-query the event plugin of this channel (this triggers profiles). */
    static void fireEvent(Context c, String ch) {
        for (String pkg : TASKER_PKGS) {
            Intent i = new Intent(REQUEST_QUERY);
            i.setPackage(pkg);
            i.putExtra(EXTRA_ACTIVITY, eventActivity(ch));
            c.sendBroadcast(i);
        }
        // Fallback for Tasker's "Intent Received": action com.geminicapture.rs118.TEXT_CAPTURED, %text, %channel
        Intent plain = new Intent("com.geminicapture.rs118.TEXT_CAPTURED");
        plain.putExtra("text", Store.text(c, ch));
        plain.putExtra("channel", ch);
        c.sendBroadcast(plain);
    }
}
