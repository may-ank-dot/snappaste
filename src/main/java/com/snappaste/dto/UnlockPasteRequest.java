package com.snappaste.dto;

import jakarta.validation.constraints.NotBlank;

public class UnlockPasteRequest {

    @NotBlank(message = "Password is required")
    private String password;

    public UnlockPasteRequest() {
    }

    public String getPassword() {
        return password;
    }

    public void setPassword(String password) {
        this.password = password;
    }
}
