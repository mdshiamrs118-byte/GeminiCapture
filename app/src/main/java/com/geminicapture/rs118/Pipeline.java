package com.geminicapture.rs118;

import android.content.Context;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** Single entry point for captures from the LSPosed hook and the accessibility service. */
final class Pipeline {
    static final ExecutorService EX = Executors.newSingleThreadExecutor();

    static boolean isTarget(String pkg) {
        return "com.google.android.googlequicksearchbox".equals(pkg) || "com.google.android.apps.bard".equals(pkg);
    }

    /** Call from a background thread (does network when forwarding is set up). */
    static void deliver(Context c, String ch, String text, String src, String via) {
        if (text == null) return;
        text = text.trim();
        boolean prompt = Store.PROMPT.equals(ch);
        if (text.length() < (prompt ? 2 : Prefs.minLen(c))) return;
        if (!prompt && Prefs.ignored(c, text)) return;
        long now = System.currentTimeMillis();
        // same text from both capture modes (or a re-render) within 30s counts once
        if (text.equals(Store.text(c, ch)) && now - Store.ts(c, ch) < 30000) return;
        Store.save(c, ch, text, src);
        History.add(c, ch, src, via, text);
        TaskerBridge.fireEvent(c, ch);
        if (!prompt) Forwarder.send(c, ch, text, src, now);
    }
}
