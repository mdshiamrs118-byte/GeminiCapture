package com.geminicapture.rs118;

final class Clean {
    /** Rough markdown to plain text (good for text-to-speech). */
    static String strip(String s) {
        if (s == null) return "";
        s = s.replaceAll("(?m)^\\s{0,3}#{1,6}\\s*", "");
        s = s.replaceAll("\\[([^\\]]+)\\]\\([^)]*\\)", "$1");
        s = s.replaceAll("```[a-zA-Z0-9]*\\n?", "");
        s = s.replaceAll("\\*\\*|__", "");
        s = s.replaceAll("(?<![\\w*])\\*(?!\\s)([^*\\n]+?)\\*(?![\\w*])", "$1");
        s = s.replaceAll("`([^`]*)`", "$1");
        s = s.replaceAll("(?m)^\\s*[-*\u2022]\\s+", "");
        return s.trim();
    }
}
