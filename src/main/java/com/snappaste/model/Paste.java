package com.snappaste.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "pastes", indexes = {
        @Index(name = "idx_paste_expires_at", columnList = "expiresAt")
})
public class Paste {

    @Id
    @Column(length = 16, nullable = false, updatable = false)
    private String id;

    @Column(nullable = false, length = 200)
    private String title;

    @Lob
    @Column(nullable = false, columnDefinition = "LONGTEXT")
    private String content;

    @Column(nullable = false, length = 50)
    private String language;

    @Column(nullable = false)
    private LocalDateTime createdAt;

    @Column
    private LocalDateTime expiresAt;

    @Column(nullable = false)
    private boolean burnOnRead;

    @Column
    private Integer remainingViews;

    @Column
    private String passwordHash;

    @Column(nullable = false)
    private boolean encrypted = false;

    @Column(nullable = false)
    private int viewCount = 0;

    public Paste() {
    }

    public Paste(String id, String title, String content, String language, LocalDateTime createdAt,
                 LocalDateTime expiresAt, boolean burnOnRead, Integer remainingViews,
                 String passwordHash, boolean encrypted) {
        this.id = id;
        this.title = title;
        this.content = content;
        this.language = language;
        this.createdAt = createdAt;
        this.expiresAt = expiresAt;
        this.burnOnRead = burnOnRead;
        this.remainingViews = remainingViews;
        this.passwordHash = passwordHash;
        this.encrypted = encrypted;
        this.viewCount = 0;
    }

    public boolean isExpired() {
        if (expiresAt != null && LocalDateTime.now().isAfter(expiresAt)) {
            return true;
        }
        return burnOnRead && remainingViews != null && remainingViews <= 0;
    }

    public boolean isPasswordProtected() {
        return passwordHash != null && !passwordHash.trim().isEmpty();
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }

    public String getContent() { return content; }
    public void setContent(String content) { this.content = content; }

    public String getLanguage() { return language; }
    public void setLanguage(String language) { this.language = language; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }

    public LocalDateTime getExpiresAt() { return expiresAt; }
    public void setExpiresAt(LocalDateTime expiresAt) { this.expiresAt = expiresAt; }

    public boolean isBurnOnRead() { return burnOnRead; }
    public void setBurnOnRead(boolean burnOnRead) { this.burnOnRead = burnOnRead; }

    public Integer getRemainingViews() { return remainingViews; }
    public void setRemainingViews(Integer remainingViews) { this.remainingViews = remainingViews; }

    public String getPasswordHash() { return passwordHash; }
    public void setPasswordHash(String passwordHash) { this.passwordHash = passwordHash; }

    public boolean isEncrypted() { return encrypted; }
    public void setEncrypted(boolean encrypted) { this.encrypted = encrypted; }

    public int getViewCount() { return viewCount; }
    public void setViewCount(int viewCount) { this.viewCount = viewCount; }

    public void incrementViewCount() {
        this.viewCount++;
        if (this.burnOnRead && this.remainingViews != null) {
            this.remainingViews = Math.max(0, this.remainingViews - 1);
        }
    }
}
