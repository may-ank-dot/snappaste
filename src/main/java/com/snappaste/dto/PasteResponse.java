package com.snappaste.dto;

import java.time.LocalDateTime;

public class PasteResponse {

    private String id;
    private String title;
    private String content; // Omitted if password-protected and locked
    private String language;
    private LocalDateTime createdAt;
    private LocalDateTime expiresAt;
    private boolean burnOnRead;
    private Integer remainingViews;
    private boolean isPasswordProtected;
    private int viewCount;

    public PasteResponse() {
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getContent() {
        return content;
    }

    public void setContent(String content) {
        this.content = content;
    }

    public String getLanguage() {
        return language;
    }

    public void setLanguage(String language) {
        this.language = language;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public LocalDateTime getExpiresAt() {
        return expiresAt;
    }

    public void setExpiresAt(LocalDateTime expiresAt) {
        this.expiresAt = expiresAt;
    }

    public boolean isBurnOnRead() {
        return burnOnRead;
    }

    public void setBurnOnRead(boolean burnOnRead) {
        this.burnOnRead = burnOnRead;
    }

    public Integer getRemainingViews() {
        return remainingViews;
    }

    public void setRemainingViews(Integer remainingViews) {
        this.remainingViews = remainingViews;
    }

    public boolean isPasswordProtected() {
        return isPasswordProtected;
    }

    public void setPasswordProtected(boolean passwordProtected) {
        isPasswordProtected = passwordProtected;
    }

    public int getViewCount() {
        return viewCount;
    }

    public void setViewCount(int viewCount) {
        this.viewCount = viewCount;
    }
}
