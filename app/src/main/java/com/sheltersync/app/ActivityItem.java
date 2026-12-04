package com.sheltersync.app;

public class ActivityItem {
    public final String category;
    public final String title;
    public final String subtitle;
    public final String status;
    public final long createdAt;

    public ActivityItem(String category, String title, String subtitle, String status, long createdAt) {
        this.category = category;
        this.title = title;
        this.subtitle = subtitle;
        this.status = status;
        this.createdAt = createdAt;
    }
}
