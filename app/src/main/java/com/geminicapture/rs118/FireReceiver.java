package com.geminicapture.rs118;

import android.app.Activity;
import android.content.BroadcastReceiver;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;

/** Tasker actions: get last text (returns variables), copy, clear, send prompt. */
public class FireReceiver extends BroadcastReceiver {
    private void res(int code, Bundle extras) {
        if (!isOrderedBroadcast()) return;
        setResultCode(code);
        if (extras != null) setResultExtras(extras);
    }

    @Override
    public void onReceive(Context c, Intent i) {
        Bundle cfg = i.getBundleExtra(TaskerBridge.EXTRA_BUNDLE);
        String op = cfg == null ? "get" : cfg.getString("op", "get");
        String ch = cfg == null ? Store.CHAT : cfg.getString("channel", Store.CHAT);

        if ("copy".equals(op)) {
            ClipboardManager cm = (ClipboardManager) c.getSystemService(Context.CLIPBOARD_SERVICE);
            cm.setPrimaryClip(ClipData.newPlainText("gemini", Store.text(c, ch)));
            res(Activity.RESULT_OK, null);
        } else if ("clear".equals(op)) {
            Store.clear(c, ch);
            res(Activity.RESULT_OK, null);
        } else if ("send".equals(op)) {
            GeminiA11yService svc = GeminiA11yService.instance;
            String prompt = cfg == null ? "" : cfg.getString("prompt", "");
            if (svc == null || prompt.isEmpty()) { res(Activity.RESULT_FIRST_USER, null); return; }
            svc.sendPrompt(prompt);
            res(Activity.RESULT_OK, null);
        } else {
            res(Activity.RESULT_OK, Store.resultExtras(c, ch));
        }
    }
}
