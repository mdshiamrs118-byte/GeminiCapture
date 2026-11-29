package com.geminicapture.rs118;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Bundle;
import java.text.DateFormat;
import java.util.Date;
import java.util.Map;
import java.util.TreeMap;

final class Store {
    private static SharedPreferences p(Context c) {
        return c.getSharedPreferences("gc", Context.MODE_PRIVATE);
    }
    static void save(Context c, String text, String src) {
        SharedPreferences sp = p(c);
        sp.edit().putString("text", text).putString("src", src)
                .putLong("ts", System.currentTimeMillis())
                .putInt("n", sp.getInt("n", 0) + 1).commit();
    }
    static String text(Context c) { return p(c).getString("text", ""); }
    static String src(Context c) { return p(c).getString("src", ""); }
    static long ts(Context c) { return p(c).getLong("ts", 0); }
    static int count(Context c) { return p(c).getInt("n", 0); }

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

    /** Variables handed back to Tasker. */
    static Bundle resultExtras(Context c) {
        Bundle vars = new Bundle();
        vars.putString("%gemini_text", text(c));
        vars.putString("%gemini_source", src(c));
        vars.putString("%gemini_time", String.valueOf(ts(c)));
        Bundle extras = new Bundle();
        extras.putBundle(TaskerBridge.VARS, vars);
        return extras;
    }
}
