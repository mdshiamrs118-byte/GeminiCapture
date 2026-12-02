package com.geminicapture.rs118;

import android.content.Context;
import android.content.SharedPreferences;
import java.util.Locale;

final class Prefs {
    static final String DEFAULT_IGNORE =
            "gemini is ai and can make mistakes\nyour privacy and gemini\ngemini can make mistakes";

    static SharedPreferences sp(Context c) { return c.getSharedPreferences("settings", Context.MODE_PRIVATE); }

    static boolean lsposed(Context c) { return sp(c).getBoolean("lsposed", true); }
    static boolean a11y(Context c) { return sp(c).getBoolean("a11y", true); }
    static boolean promptDetect(Context c) { return sp(c).getBoolean("promptDetect", true); }
    static boolean chatAll(Context c) { return sp(c).getBoolean("chatAll", false); }
    static boolean popupAll(Context c) { return sp(c).getBoolean("popupAll", true); }
    static boolean forwardPlain(Context c) { return sp(c).getBoolean("forwardPlain", false); }

    static int num(Context c, String key, int def) {
        try { return Integer.parseInt(sp(c).getString(key, "").trim()); } catch (Exception e) { return def; }
    }
    static int minLen(Context c) { return num(c, "minLen", 30); }
    static long settleMs(Context c) { return num(c, "settleMs", 1800); }
    static int historyMax(Context c) { return Math.max(10, num(c, "historyMax", 500)); }

    static String str(Context c, String key, String def) { return sp(c).getString(key, def).trim(); }
    static String webhook(Context c) { return str(c, "webhook", ""); }
    static String tgToken(Context c) { return str(c, "tgToken", ""); }
    static String tgChat(Context c) { return str(c, "tgChat", ""); }

    static String[] stopWords(Context c) {
        String[] parts = str(c, "stopWords", "stop").toLowerCase(Locale.ROOT).split(",");
        for (int i = 0; i < parts.length; i++) parts[i] = parts[i].trim();
        return parts;
    }

    static boolean ignored(Context c, String text) {
        String low = text.toLowerCase(Locale.ROOT);
        for (String line : sp(c).getString("ignore", DEFAULT_IGNORE).split("\n")) {
            String t = line.trim().toLowerCase(Locale.ROOT);
            if (!t.isEmpty() && low.contains(t)) return true;
        }
        return false;
    }
}
