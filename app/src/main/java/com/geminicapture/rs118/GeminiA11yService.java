package com.geminicapture.rs118;

import android.accessibilityservice.AccessibilityService;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.accessibility.AccessibilityEvent;
import android.view.accessibility.AccessibilityNodeInfo;
import android.view.accessibility.AccessibilityWindowInfo;
import android.widget.Toast;

import java.io.File;
import java.io.FileWriter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** Non-LSPosed capture: reads Gemini / Google assistant text from the screen. */
public class GeminiA11yService extends AccessibilityService {
    static volatile GeminiA11yService instance;

    private final Handler h = new Handler(Looper.getMainLooper());
    private final Map<String, State> states = new HashMap<>();
    private boolean scanPending;
    private int events, scans;
    private long lastStat;

    static class State {
        String cand, sent, lastInput, pkg;
        long changedAt;
        boolean generating;
        Runnable flush;
    }

    static class Item {
        String text;
        boolean clickable;
    }

    static class Walk {
        List<Item> items = new ArrayList<>();
        String input;
        boolean editable, generating;
        int nodes;
        String[] stop;
    }

    interface Pred { boolean ok(AccessibilityNodeInfo n); }

    @Override
    protected void onServiceConnected() {
        instance = this;
        Toast.makeText(this, "Gemini Capture: accessibility connected", Toast.LENGTH_SHORT).show();
        report("connected");
    }

    @Override public boolean onUnbind(Intent i) { instance = null; return super.onUnbind(i); }
    @Override public void onDestroy() { instance = null; super.onDestroy(); }
    @Override public void onInterrupt() { }

    @Override
    public void onAccessibilityEvent(AccessibilityEvent e) {
        if (!Prefs.a11y(this)) return;
        CharSequence p = e.getPackageName();
        if (p == null || !Pipeline.isTarget(p.toString())) return;
        events++;
        if (!scanPending) {
            scanPending = true;
            h.postDelayed(new Runnable() {
                @Override public void run() { scanPending = false; scan(); }
            }, 250);
        }
    }

    // ---------------------------------------------------------------- scanning

    private List<AccessibilityNodeInfo> targetRoots() {
        List<AccessibilityNodeInfo> out = new ArrayList<>();
        List<AccessibilityWindowInfo> ws = getWindows();
        if (ws == null) return out;
        for (AccessibilityWindowInfo w : ws) {
            AccessibilityNodeInfo r = w.getRoot();
            if (r == null) continue;
            CharSequence pc = r.getPackageName();
            if (pc != null && Pipeline.isTarget(pc.toString())) out.add(r);
            else r.recycle();
        }
        return out;
    }

    private void scan() {
        scans++;
        Map<String, Walk> walks = new LinkedHashMap<>();
        Map<String, String> pkgs = new HashMap<>();
        String[] stop = Prefs.stopWords(this);
        for (AccessibilityNodeInfo root : targetRoots()) {
            try {
                String pkg = root.getPackageName().toString();
                String ch = Store.channelFor(pkg);
                Walk wk = walks.get(ch);
                if (wk == null) { wk = new Walk(); wk.stop = stop; walks.put(ch, wk); }
                pkgs.put(ch, pkg);
                walk(root, 0, wk);
            } finally { root.recycle(); }
        }
        for (Map.Entry<String, Walk> e : walks.entrySet()) handle(e.getKey(), pkgs.get(e.getKey()), e.getValue());
        if (System.currentTimeMillis() - lastStat > 2000) report("scan");
    }

    private void walk(AccessibilityNodeInfo n, int depth, Walk wk) {
        if (n == null || depth > 50 || wk.nodes > 3000) return;
        wk.nodes++;
        CharSequence t = n.getText();
        CharSequence d = n.getContentDescription();
        boolean click = n.isClickable();
        if (n.isEditable()) {
            wk.editable = true;
            if (t != null && t.length() > 0 && !n.isShowingHintText()) wk.input = t.toString();
        } else if (t != null && t.length() > 0 && n.isVisibleToUser()) {
            Item it = new Item();
            it.text = t.toString();
            it.clickable = click;
            wk.items.add(it);
        }
        if (click) {
            String label = ((t == null ? "" : t) + " " + (d == null ? "" : d)).toLowerCase(Locale.ROOT);
            for (String s : wk.stop) if (!s.isEmpty() && label.contains(s)) wk.generating = true;
        }
        int cnt = n.getChildCount();
        for (int i = 0; i < cnt; i++) {
            AccessibilityNodeInfo c = n.getChild(i);
            if (c != null) {
                try { walk(c, depth + 1, wk); } finally { c.recycle(); }
            }
        }
    }

    private State state(final String ch) {
        State s = states.get(ch);
        if (s != null) return s;
        final State ns = new State();
        ns.flush = new Runnable() {
            @Override public void run() {
                long now = System.currentTimeMillis();
                if (ns.generating && now - ns.changedAt < 15000) { h.postDelayed(this, 700); return; }
                final String c = ns.cand;
                if (c == null || c.equals(ns.sent)) return;
                ns.sent = c;
                final String pkg = ns.pkg == null ? "" : ns.pkg;
                Pipeline.EX.execute(new Runnable() {
                    @Override public void run() {
                        Pipeline.deliver(getApplicationContext(), ch, c, pkg, "accessibility");
                    }
                });
            }
        };
        states.put(ch, ns);
        return ns;
    }

    private void handle(String ch, final String pkg, Walk wk) {
        State s = state(ch);
        s.pkg = pkg;
        s.generating = wk.generating;

        // prompt detection: the input box had text, and is now present but empty
        if (Prefs.promptDetect(this) && wk.editable) {
            if (wk.input != null && !wk.input.isEmpty()) {
                s.lastInput = wk.input;
            } else if (s.lastInput != null) {
                final String pr = s.lastInput.trim();
                s.lastInput = null;
                if (pr.length() >= 2) {
                    Pipeline.EX.execute(new Runnable() {
                        @Override public void run() {
                            Pipeline.deliver(getApplicationContext(), Store.PROMPT, pr, pkg, "accessibility");
                        }
                    });
                }
            }
        }

        String cand = extract(ch, wk);
        if (cand != null && !cand.equals(s.sent) && !cand.equals(s.cand)) {
            s.cand = cand;
            s.changedAt = System.currentTimeMillis();
            h.removeCallbacks(s.flush);
            h.postDelayed(s.flush, Prefs.settleMs(this));
        }
    }

    private String extract(String ch, Walk wk) {
        int min = Prefs.minLen(this);
        boolean all = Store.CHAT.equals(ch) ? Prefs.chatAll(this) : Prefs.popupAll(this);
        if (all) {
            StringBuilder sb = new StringBuilder();
            for (Item it : wk.items) {
                if (it.clickable || Prefs.ignored(this, it.text)) continue;
                if (sb.length() > 0) sb.append('\n');
                sb.append(it.text);
            }
            String r = sb.toString().trim();
            return r.length() >= min ? r : null;
        }
        for (int i = wk.items.size() - 1; i >= 0; i--) {
            Item it = wk.items.get(i);
            if (it.clickable || it.text.length() < min || Prefs.ignored(this, it.text)) continue;
            return it.text.trim();
        }
        return null;
    }

    private void report(String why) {
        lastStat = System.currentTimeMillis();
        StringBuilder sb = new StringBuilder(why + ": events=" + events + " scans=" + scans);
        for (Map.Entry<String, State> e : states.entrySet()) {
            String c = e.getValue().cand;
            sb.append("\n  ").append(e.getKey()).append(": ")
                    .append(c == null ? "(no candidate)" : c.substring(0, Math.min(60, c.length())).replace('\n', ' '));
        }
        Store.putStat(this, "accessibility", sb.toString());
    }

    // ---------------------------------------------------------------- send prompt

    private AccessibilityNodeInfo find(AccessibilityNodeInfo n, Pred p, int d) {
        if (n == null || d > 50) return null;
        if (p.ok(n)) return n;
        int cnt = n.getChildCount();
        for (int i = 0; i < cnt; i++) {
            AccessibilityNodeInfo r = find(n.getChild(i), p, d + 1);
            if (r != null) return r;
        }
        return null;
    }

    private AccessibilityNodeInfo findInTargets(Pred p) {
        for (AccessibilityNodeInfo root : targetRoots()) {
            AccessibilityNodeInfo r = find(root, p, 0);
            if (r != null) return r;
        }
        return null;
    }

    private boolean trySetText(String prompt) {
        AccessibilityNodeInfo e = findInTargets(new Pred() {
            @Override public boolean ok(AccessibilityNodeInfo n) { return n.isEditable() && n.isVisibleToUser(); }
        });
        if (e == null) return false;
        e.performAction(AccessibilityNodeInfo.ACTION_FOCUS);
        Bundle a = new Bundle();
        a.putCharSequence(AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE, prompt);
        return e.performAction(AccessibilityNodeInfo.ACTION_SET_TEXT, a);
    }

    private boolean clickSend() {
        AccessibilityNodeInfo n = findInTargets(new Pred() {
            @Override public boolean ok(AccessibilityNodeInfo x) {
                CharSequence t = x.getText(), d = x.getContentDescription();
                String label = ((t == null ? "" : t) + " " + (d == null ? "" : d)).toLowerCase(Locale.ROOT);
                return label.contains("send") && !label.contains("feedback") && x.isVisibleToUser();
            }
        });
        while (n != null && !n.isClickable()) n = n.getParent();
        return n != null && n.performAction(AccessibilityNodeInfo.ACTION_CLICK);
    }

    /** Types the prompt into the open Gemini input and presses send. Fire-and-forget. */
    void sendPrompt(final String prompt) {
        h.post(new Runnable() {
            int tries;
            @Override public void run() {
                if (!trySetText(prompt)) {
                    if (++tries < 12) h.postDelayed(this, 400);
                    return;
                }
                h.postDelayed(new Runnable() {
                    int t2;
                    @Override public void run() {
                        if (!clickSend() && ++t2 < 10) h.postDelayed(this, 300);
                    }
                }, 400);
            }
        });
    }

    // ---------------------------------------------------------------- screen dump (for tuning)

    void dumpIn(long ms) {
        Toast.makeText(this, "Open Gemini now. Dumping in " + (ms / 1000) + "s", Toast.LENGTH_LONG).show();
        h.postDelayed(new Runnable() {
            @Override public void run() { dumpNow(); }
        }, ms);
    }

    private void dumpNode(AccessibilityNodeInfo n, int depth, StringBuilder sb) {
        if (n == null || depth > 50 || sb.length() > 150000) return;
        for (int i = 0; i < depth; i++) sb.append(' ');
        String cls = n.getClassName() == null ? "?" : n.getClassName().toString();
        sb.append(cls.substring(cls.lastIndexOf('.') + 1));
        CharSequence t = n.getText(), d = n.getContentDescription();
        if (t != null) sb.append(" t=\"").append(cut(t.toString())).append('"');
        if (d != null) sb.append(" d=\"").append(cut(d.toString())).append('"');
        if (n.getViewIdResourceName() != null) sb.append(" id=").append(n.getViewIdResourceName());
        if (n.isClickable()) sb.append(" [click]");
        if (n.isEditable()) sb.append(" [edit]");
        if (!n.isVisibleToUser()) sb.append(" [hidden]");
        sb.append('\n');
        int cnt = n.getChildCount();
        for (int i = 0; i < cnt; i++) {
            AccessibilityNodeInfo c = n.getChild(i);
            if (c != null) {
                try { dumpNode(c, depth + 1, sb); } finally { c.recycle(); }
            }
        }
    }

    private static String cut(String s) {
        s = s.replace('\n', ' ');
        return s.length() > 200 ? s.substring(0, 200) + "..." : s;
    }

    private void dumpNow() {
        StringBuilder sb = new StringBuilder();
        for (AccessibilityNodeInfo root : targetRoots()) {
            try {
                sb.append("== window of ").append(root.getPackageName()).append('\n');
                dumpNode(root, 0, sb);
            } finally { root.recycle(); }
        }
        if (sb.length() == 0) sb.append("(no Gemini / Google window found)");
        String out = sb.toString();
        try {
            File f = new File(getExternalFilesDir(null), "dump.txt");
            FileWriter w = new FileWriter(f);
            w.write(out);
            w.close();
        } catch (Exception ignored) { }
        ClipboardManager cm = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
        cm.setPrimaryClip(ClipData.newPlainText("gemini dump", out));
        Toast.makeText(this, "Screen dump copied to clipboard (" + out.length() + " chars)", Toast.LENGTH_LONG).show();
    }
}
