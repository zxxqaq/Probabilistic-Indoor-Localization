package com.sps.locationandaction3;

public class LogEntry {
    public final String tag;
    public final String message;
    public final int color;

    public LogEntry(String tag, String message, int color) {
        this.tag = tag;
        this.message = message;
        this.color = color;
    }
}