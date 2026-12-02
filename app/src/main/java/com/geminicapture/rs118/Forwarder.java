package com.geminicapture.rs118;

import android.content.Context;

import org.json.JSONObject;

import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;

final class Forwarder {
    static void send(Context c, String ch, String text, String src, long ts) {
        if (Prefs.forwardPlain(c)) text = Clean.strip(text);
        String hook = Prefs.webhook(c);
        if (!hook.isEmpty()) {
            try {
                JSONObject o = new JSONObject();
                o.put("channel", ch); o.put("text", text); o.put("source", src); o.put("time", ts);
                post(hook, "application/json", o.toString());
            } catch (Exception ignored) { }
        }
        String tok = Prefs.tgToken(c), chat = Prefs.tgChat(c);
        if (!tok.isEmpty() && !chat.isEmpty()) {
            try {
                String t = text.length() > 4000 ? text.substring(0, 4000) : text;
                post("https://api.telegram.org/bot" + tok + "/sendMessage",
                        "application/x-www-form-urlencoded",
                        "chat_id=" + URLEncoder.encode(chat, "UTF-8") + "&text=" + URLEncoder.encode(t, "UTF-8"));
            } catch (Exception ignored) { }
        }
    }

    private static void post(String url, String type, String body) throws Exception {
        HttpURLConnection h = (HttpURLConnection) new URL(url).openConnection();
        h.setConnectTimeout(4000);
        h.setReadTimeout(4000);
        h.setRequestMethod("POST");
        h.setDoOutput(true);
        h.setRequestProperty("Content-Type", type);
        OutputStream o = h.getOutputStream();
        o.write(body.getBytes("UTF-8"));
        o.close();
        h.getResponseCode();
        h.disconnect();
    }
}
