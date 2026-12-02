package com.geminicapture.rs118;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Bundle;
import java.text.DateFormat;
import java.util.Date;
import java.util.Map;
import java.util.TreeMap;

final class Store {
    static final String CHAT = "chat", POPUP = "popup", PROMPT = "prompt";

    private static SharedPreferences p(Context c) {
        return c.getSharedPreferences("gc", Context.MODE_PRIVATE);
    }
    /** Gemini app = chat; Google app overlay = popup. */
    static String channelFor(String pkg) {
        return "com.google.android.apps.bard".equals(pkg) ? CHAT : POPUP;
    }
    static void save(Context c, String ch, String text, String src) {
        SharedPreferences sp = p(c);
        sp.edit().putString("text_" + ch, text).putString("src_" + ch, src)
                .putLong("ts_" + ch, System.currentTimeMillis())
                .putInt("n_" + ch, sp.getInt("n_" + ch, 0) + 1).commit();
    }
    static void clear(Context c, String ch) {
        p(c).edit().remove("text_" + ch).remove("src_" + ch).remove("ts_" + ch).commit();
    }
    static String text(Context c, String ch) { return p(c).getString("text_" + ch, ""); }
    static String src(Context c, String ch) { return p(c).getString("src_" + ch, ""); }
    static long ts(Context c, String ch) { return p(c).getLong("ts_" + ch, 0); }
    static int count(Context c, String ch) { return p(c).getInt("n_" + ch, 0); }

    static void putStat(Context c, String proc, String info) {
        p(c).edit().putString("proc:" + proc,
                DateFormat.getTimeInstance().format(new Date()) + "  " + info).commit();
    }
    static String stats(Context c) {
        StringBuilder sb = new StringBuilder();
        for (Map.Entry<String, ?> e : new TreeMap<>(p(c).getAll()).entrySet())
            if (e.getKey().startsWith("proc:"))
                sb.append(e.getKey().substring(5)).append("\n").append(e.getValue()).append("\n\n");
        return sb.toString();
    }

    /** Variables handed back to Tasker for one channel. */
    static Bundle resultExtras(Context c, String ch) {
        String text = text(c, ch);
        Bundle vars = new Bundle();
        vars.putString("%gemini_" + ch + "_text", text);
        vars.putString("%gemini_" + ch + "_plain", Clean.strip(text));
        vars.putString("%gemini_" + ch + "_time", String.valueOf(ts(c, ch)));
        Bundle extras = new Bundle();
        extras.putBundle(TaskerBridge.VARS, vars);
        return extras;
    }
}
