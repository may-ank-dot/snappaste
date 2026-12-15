package com.snappaste.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public class CreatePasteRequest {

    @NotBlank(message = "Title is required")
    @Size(max = 200, message = "Title must not exceed 200 characters")
    private String title;

    @NotBlank(message = "Content is required")
    @Size(max = 500_000, message = "Content must not exceed 500KB")
    private String content;

    @NotBlank(message = "Language is required")
    @Size(max = 50, message = "Language must not exceed 50 characters")
    private String language;

    @NotBlank(message = "Expiry option is required")
    private String expiryOption;

    @Size(max = 128, message = "Password must not exceed 128 characters")
    private String password;

    public CreatePasteRequest() {}

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }

    public String getContent() { return content; }
    public void setContent(String content) { this.content = content; }

    public String getLanguage() { return language; }
    public void setLanguage(String language) { this.language = language; }

    public String getExpiryOption() { return expiryOption; }
    public void setExpiryOption(String expiryOption) { this.expiryOption = expiryOption; }

    public String getPassword() { return password; }
    public void setPassword(String password) { this.password = password; }
}
