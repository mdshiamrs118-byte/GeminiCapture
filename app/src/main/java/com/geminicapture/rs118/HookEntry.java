package com.geminicapture.rs118;

import android.app.AndroidAppHelper;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.os.Handler;
import android.os.Looper;
import android.text.StaticLayout;
import android.text.TextPaint;
import android.widget.EditText;
import android.widget.TextView;

import java.util.Arrays;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;

import de.robv.android.xposed.IXposedHookLoadPackage;
import de.robv.android.xposed.XC_MethodHook;
import de.robv.android.xposed.XC_MethodReplacement;
import de.robv.android.xposed.XposedBridge;
import de.robv.android.xposed.XposedHelpers;
import de.robv.android.xposed.callbacks.XC_LoadPackage.LoadPackageParam;

public class HookEntry implements IXposedHookLoadPackage {

    static final String SELF = "com.geminicapture.rs118";
    static final String ACTION = "com.geminicapture.rs118.CAPTURED";

    // ---- tweak these ----
    static final boolean DEBUG = true;      // logs captures to LSPosed log
    static final int MIN_LEN = 30;          // ignore texts shorter than this
    static final long SETTLE_MS = 1800;     // reply counts as finished after this much silence
    static final int MAX_LEN = 100_000;
    static final Set<String> TARGETS = new HashSet<>(Arrays.asList(
            "com.google.android.googlequicksearchbox",   // Google app (overlay assistant)
            "com.google.android.apps.bard"));            // standalone Gemini app
    static final String[] IGNORE = {
            "gemini is ai and can make mistakes",
            "your privacy and gemini",
            "gemini can make mistakes"
    };

    @Override
    public void handleLoadPackage(LoadPackageParam p) {
        if (SELF.equals(p.packageName)) {
            try {
                XposedHelpers.findAndHookMethod(SELF + ".MainActivity", p.classLoader,
                        "isModuleActive", XC_MethodReplacement.returnConstant(true));
            } catch (Throwable t) { XposedBridge.log("GC: self hook failed " + t); }
            return;
        }
        if (!TARGETS.contains(p.packageName)) return;

        final Capturer cap = new Capturer(p.packageName);
        XposedBridge.log("GC: loaded in " + p.packageName + " / " + p.processName);

        // 1) classic Views
        try {
            XposedHelpers.findAndHookMethod(TextView.class, "setText",
                    CharSequence.class, TextView.BufferType.class, boolean.class, int.class,
                    new XC_MethodHook() {
                        @Override protected void afterHookedMethod(MethodHookParam param) {
                            CharSequence cs = (CharSequence) param.args[0];
                            if (cs == null || cs.length() < MIN_LEN) return;
                            if (param.thisObject instanceof EditText) return;
                            cap.offer(cs.toString(), "TextView:" + param.thisObject.getClass().getName());
                        }
                    });
        } catch (Throwable t) { XposedBridge.log("GC: TextView hook failed " + t); }

        // 2) anything laid out through StaticLayout (this includes Jetpack Compose text)
        try {
            XposedHelpers.findAndHookMethod(StaticLayout.Builder.class, "obtain",
                    CharSequence.class, int.class, int.class, TextPaint.class, int.class,
                    new XC_MethodHook() {
                        @Override protected void beforeHookedMethod(MethodHookParam param) {
                            CharSequence s = (CharSequence) param.args[0];
                            int st = (Integer) param.args[1], en = (Integer) param.args[2];
                            if (s == null || en - st < MIN_LEN) return;
                            try { cap.offer(s.subSequence(st, en).toString(), "StaticLayout"); }
                            catch (Throwable ignored) { }
                        }
                    });
        } catch (Throwable t) { XposedBridge.log("GC: StaticLayout hook failed " + t); }
    }

    static class Capturer {
        final String pkg;
        final Handler h = new Handler(Looper.getMainLooper());
        String best, bestHow, lastSent;

        Capturer(String pkg) { this.pkg = pkg; }

        final Runnable flush = new Runnable() {
            @Override public void run() {
                String t, how;
                synchronized (Capturer.this) { t = best; how = bestHow; best = null; }
                if (t == null || t.equals(lastSent)) return;
                lastSent = t;
                if (DEBUG) XposedBridge.log("GC: captured " + t.length() + " chars via " + how
                        + " :: " + t.substring(0, Math.min(80, t.length())).replace('\n', ' '));
                send(t);
            }
        };

        void offer(String text, String how) {
            String t = text.trim();
            if (t.length() < MIN_LEN) return;
            String low = t.toLowerCase(Locale.ROOT);
            for (String ig : IGNORE) if (low.contains(ig)) return;
            synchronized (this) {
                if (best == null || t.length() >= best.length()) { best = t; bestHow = how; }
            }
            h.removeCallbacks(flush);
            h.postDelayed(flush, SETTLE_MS);
        }

        void send(String t) {
            try {
                Context ctx = AndroidAppHelper.currentApplication();
                if (ctx == null) return;
                if (t.length() > MAX_LEN) t = t.substring(0, MAX_LEN);
                Intent i = new Intent(ACTION);
                i.setComponent(new ComponentName(SELF, SELF + ".CaptureReceiver"));
                i.addFlags(Intent.FLAG_INCLUDE_STOPPED_PACKAGES);
                i.putExtra("text", t);
                i.putExtra("source", pkg);
                ctx.sendBroadcast(i);
            } catch (Throwable e) { XposedBridge.log("GC: send failed " + e); }
        }
    }
}
