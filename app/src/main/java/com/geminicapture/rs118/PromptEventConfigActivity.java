package com.geminicapture.rs118;

public class PromptEventConfigActivity extends EventConfigActivity {
    @Override String channel() { return Store.PROMPT; }
    @Override String title() { return "Gemini Prompt Sent"; }
}
