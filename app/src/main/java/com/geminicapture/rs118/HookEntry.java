package com.geminicapture.rs118;

import android.app.AndroidAppHelper;
import android.app.Application;
import android.app.Instrumentation;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.os.Handler;
import android.os.Looper;
import android.text.Layout;
import android.text.StaticLayout;
import android.text.TextPaint;
import android.widget.EditText;
import android.widget.TextView;

import java.util.ArrayDeque;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;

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
    static final boolean DEBUG = true;
    static final int MIN_LEN = 30;
    static final long SETTLE_MS = 1800;
    static final int MAX_LEN = 100_000;
    static final Set<String> TARGETS = new HashSet<>(Arrays.asList(
            "com.google.android.googlequicksearchbox",
            "com.google.android.apps.bard"));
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

        final Capturer cap = new Capturer(p.packageName, p.processName);
        XposedBridge.log("GC: loaded in " + p.packageName + " / " + p.processName);

        // Heartbeat: proves the hook is loaded AND can reach the app
        try {
            XposedHelpers.findAndHookMethod(Instrumentation.class, "callApplicationOnCreate",
                    Application.class, new XC_MethodHook() {
                        @Override protected void afterHookedMethod(MethodHookParam param) {
                            cap.sendStats((Context) param.args[0], "loaded");
                        }
                    });
        } catch (Throwable t) { XposedBridge.log("GC: heartbeat hook failed " + t); }

        // 1) TextView.setText
        try {
            XposedHelpers.findAndHookMethod(TextView.class, "setText",
                    CharSequence.class, TextView.BufferType.class, boolean.class, int.class,
                    new XC_MethodHook() {
                        @Override protected void afterHookedMethod(MethodHookParam param) {
                            cap.tv.incrementAndGet();
                            CharSequence cs = (CharSequence) param.args[0];
                            if (cs == null) { cap.touch(); return; }
                            if (param.thisObject instanceof EditText) return;
                            if (cs.length() >= 20) cap.note(cs.toString(), "TextView");
                            if (cs.length() >= MIN_LEN)
                                cap.offer(cs.toString(), "TextView:" + param.thisObject.getClass().getName());
                            cap.touch();
                        }
                    });
        } catch (Throwable t) { XposedBridge.log("GC: TextView hook failed " + t); }

        // 2) StaticLayout.Builder (Compose + TextView layouts)
        try {
            XposedHelpers.findAndHookMethod(StaticLayout.Builder.class, "obtain",
                    CharSequence.class, int.class, int.class, TextPaint.class, int.class,
                    new XC_MethodHook() {
                        @Override protected void beforeHookedMethod(MethodHookParam param) {
                            cap.sl.incrementAndGet();
                            CharSequence s = (CharSequence) param.args[0];
                            int st = (Integer) param.args[1], en = (Integer) param.args[2];
                            if (s != null && en - st >= 20) {
                                try {
                                    String t = s.subSequence(st, en).toString();
                                    cap.note(t, "StaticLayout");
                                    if (t.length() >= MIN_LEN) cap.offer(t, "StaticLayout");
                                } catch (Throwable ignored) { }
                            }
                            cap.touch();
                        }
                    });
        } catch (Throwable t) { XposedBridge.log("GC: StaticLayout hook failed " + t); }

        // 3) Layout.draw: whatever text is actually painted on screen (Compose, TextView, anything using Layout)
        try {
            XposedHelpers.findAndHookMethod(Layout.class, "draw",
                    Canvas.class, Path.class, Paint.class, int.class,
                    new XC_MethodHook() {
                        @Override protected void beforeHookedMethod(MethodHookParam param) {
                            cap.ly.incrementAndGet();
                            try {
                                CharSequence t = ((Layout) param.thisObject).getText();
                                if (t != null && t.length() >= 20) {
                                    String s = t.toString();
                                    cap.note(s, "Layout.draw");
                                    if (s.length() >= MIN_LEN) cap.offer(s, "Layout.draw");
                                }
                            } catch (Throwable ignored) { }
                            cap.touch();
                        }
                    });
        } catch (Throwable t) { XposedBridge.log("GC: Layout.draw hook failed " + t); }

        // 4) Canvas text drawing: diagnostics only (tells us if text is drawn without Layout)
        final XC_MethodHook canvasHook = new XC_MethodHook() {
            @Override protected void beforeHookedMethod(MethodHookParam param) {
                cap.cv.incrementAndGet();
                try {
                    Object a = param.args[0];
                    if (a instanceof String) {
                        if (((String) a).length() >= 20) cap.note((String) a, "Canvas");
                    } else if (a instanceof CharSequence && param.args[1] instanceof Integer) {
                        int s = (Integer) param.args[1], e = (Integer) param.args[2];
                        if (e - s >= 20) cap.note(((CharSequence) a).subSequence(s, e).toString(), "Canvas");
                    }
                } catch (Throwable ignored) { }
                cap.touch();
            }
        };
        try {
            Class<?> bc = Class.forName("android.graphics.BaseCanvas");
            try { XposedHelpers.findAndHookMethod(bc, "drawText", String.class, float.class, float.class, Paint.class, canvasHook); } catch (Throwable t) { XposedBridge.log("GC: canvas1 " + t); }
            try { XposedHelpers.findAndHookMethod(bc, "drawText", CharSequence.class, int.class, int.class, float.class, float.class, Paint.class, canvasHook); } catch (Throwable t) { XposedBridge.log("GC: canvas2 " + t); }
            try { XposedHelpers.findAndHookMethod(bc, "drawTextRun", CharSequence.class, int.class, int.class, int.class, int.class, float.class, float.class, boolean.class, Paint.class, canvasHook); } catch (Throwable t) { XposedBridge.log("GC: canvas3 " + t); }
        } catch (Throwable t) { XposedBridge.log("GC: BaseCanvas hooks failed " + t); }
    }

    static class Capturer {
        final String pkg, proc;
        final Handler h = new Handler(Looper.getMainLooper());
        final AtomicInteger tv = new AtomicInteger(), sl = new AtomicInteger(),
                ly = new AtomicInteger(), cv = new AtomicInteger(), statsSent = new AtomicInteger();
        final AtomicBoolean statsPending = new AtomicBoolean();
        final ArrayDeque<String> ring = new ArrayDeque<>();
        String best, bestHow;
        volatile String lastSent;

        Capturer(String pkg, String proc) { this.pkg = pkg; this.proc = proc; }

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

        final Runnable statsRun = new Runnable() {
            @Override public void run() {
                statsPending.set(false);
                if (statsSent.incrementAndGet() > 200) return;
                sendStats(AndroidAppHelper.currentApplication(), "activity");
            }
        };

        void touch() {
            if (statsPending.compareAndSet(false, true)) h.postDelayed(statsRun, 2000);
        }

        void note(String t, String how) {
            String pv = (t.length() > 70 ? t.substring(0, 70) : t).replace('\n', ' ');
            String e = "[" + how + "] " + pv;
            synchronized (ring) {
                if (ring.contains(e)) return;
                ring.addLast(e);
                if (ring.size() > 6) ring.removeFirst();
            }
        }

        void offer(String text, String how) {
            String t = text.trim();
            if (t.length() < MIN_LEN) return;
            if (t.equals(lastSent)) return;
            String low = t.toLowerCase(Locale.ROOT);
            for (String ig : IGNORE) if (low.contains(ig)) return;
            synchronized (this) {
                if (t.equals(best)) return;
                if (best == null || t.length() >= best.length()) { best = t; bestHow = how; }
            }
            h.removeCallbacks(flush);
            h.postDelayed(flush, SETTLE_MS);
        }

        Intent base() {
            Intent i = new Intent(ACTION);
            i.setComponent(new ComponentName(SELF, SELF + ".CaptureReceiver"));
            i.addFlags(Intent.FLAG_INCLUDE_STOPPED_PACKAGES);
            return i;
        }

        void send(String t) {
            try {
                Context ctx = AndroidAppHelper.currentApplication();
                if (ctx == null) { XposedBridge.log("GC: no context to send"); return; }
                if (t.length() > MAX_LEN) t = t.substring(0, MAX_LEN);
                Intent i = base();
                i.putExtra("text", t);
                i.putExtra("source", pkg);
                ctx.sendBroadcast(i);
            } catch (Throwable e) { XposedBridge.log("GC: send failed " + e); }
        }

        void sendStats(Context ctx, String why) {
            try {
                if (ctx == null) return;
                StringBuilder sb = new StringBuilder();
                sb.append(why).append(": TextView=").append(tv.get())
                        .append(" StaticLayout=").append(sl.get())
                        .append(" Layout.draw=").append(ly.get())
                        .append(" Canvas=").append(cv.get())
                        .append("\nrecent long texts seen:");
                synchronized (ring) { for (String s : ring) sb.append("\n  ").append(s); }
                if (DEBUG) XposedBridge.log("GC: " + proc + " " + sb.toString().replace('\n', ' '));
                Intent i = base();
                i.putExtra("kind", "stats");
                i.putExtra("proc", proc);
                i.putExtra("info", sb.toString());
                ctx.sendBroadcast(i);
            } catch (Throwable e) { XposedBridge.log("GC: stats failed " + e); }
        }
    }
}
