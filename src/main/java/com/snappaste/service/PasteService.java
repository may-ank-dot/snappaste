package com.snappaste.service;

import com.snappaste.dto.CreatePasteRequest;
import com.snappaste.dto.PasteResponse;
import com.snappaste.model.Paste;
import com.snappaste.repository.PasteRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.Optional;

@Service
public class PasteService {

    private final PasteRepository pasteRepository;
    private final PasswordEncoder passwordEncoder;
    private final EncryptionService encryptionService;
    private static final String CHARACTERS = "abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789";
    private static final SecureRandom RANDOM = new SecureRandom();

    public PasteService(PasteRepository pasteRepository,
                        PasswordEncoder passwordEncoder,
                        EncryptionService encryptionService) {
        this.pasteRepository = pasteRepository;
        this.passwordEncoder = passwordEncoder;
        this.encryptionService = encryptionService;
    }

    @Transactional
    public PasteResponse createPaste(CreatePasteRequest request) {
        String id = generateUniqueId();
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime expiresAt = null;
        boolean burnOnRead = false;
        Integer remainingViews = null;

        String expiry = request.getExpiryOption() != null ? request.getExpiryOption().toLowerCase() : "24h";

        switch (expiry) {
            case "burn" -> {
                burnOnRead = true;
                remainingViews = 1;
            }
            case "15m" -> expiresAt = now.plusMinutes(15);
            case "1h" -> expiresAt = now.plusHours(1);
            case "24h" -> expiresAt = now.plusDays(1);
            case "7d" -> expiresAt = now.plusDays(7);
            case "never" -> expiresAt = null;
            default -> expiresAt = now.plusDays(1);
        }

        String rawPassword = (request.getPassword() != null && !request.getPassword().trim().isEmpty())
                ? request.getPassword().trim()
                : null;

        String passwordHash = null;
        String storedContent = request.getContent();
        boolean encrypted = false;

        if (rawPassword != null) {
            passwordHash = passwordEncoder.encode(rawPassword);
            storedContent = encryptionService.encrypt(request.getContent(), rawPassword);
            encrypted = true;
        }

        Paste paste = new Paste(
                id,
                request.getTitle().trim(),
                storedContent,
                request.getLanguage().trim(),
                now,
                expiresAt,
                burnOnRead,
                remainingViews,
                passwordHash,
                encrypted
        );

        Paste saved = pasteRepository.save(paste);
        // Return original plaintext on initial creation response so UI can display/preview it immediately
        return mapToResponse(saved, request.getContent());
    }

    @Transactional
    public Optional<PasteResponse> getPasteMetadata(String id) {
        Optional<Paste> optionalPaste = pasteRepository.findByIdForUpdate(id);
        if (optionalPaste.isEmpty()) {
            return Optional.empty();
        }

        Paste paste = optionalPaste.get();
        if (paste.isExpired()) {
            pasteRepository.delete(paste);
            return Optional.empty();
        }

        if (paste.isPasswordProtected()) {
            return Optional.of(mapToResponse(paste, null)); // Hide content until unlocked
        } else {
            return Optional.of(getAndAccessPaste(paste, paste.getContent()));
        }
    }

    @Transactional
    public Optional<PasteResponse> unlockPaste(String id, String rawPassword) {
        Optional<Paste> optionalPaste = pasteRepository.findByIdForUpdate(id);
        if (optionalPaste.isEmpty()) {
            return Optional.empty();
        }

        Paste paste = optionalPaste.get();
        if (paste.isExpired()) {
            pasteRepository.delete(paste);
            return Optional.empty();
        }

        if (!paste.isPasswordProtected()) {
            return Optional.of(getAndAccessPaste(paste, paste.getContent()));
        }

        String trimmedPassword = rawPassword != null ? rawPassword.trim() : "";
        if (trimmedPassword.isEmpty() || !passwordEncoder.matches(trimmedPassword, paste.getPasswordHash())) {
            throw new IllegalArgumentException("Invalid password provided for paste");
        }

        String plainContent = paste.isEncrypted()
                ? encryptionService.decrypt(paste.getContent(), trimmedPassword)
                : paste.getContent();

        return Optional.of(getAndAccessPaste(paste, plainContent));
    }

    @Transactional
    public Optional<String> getRawContent(String id, String rawPassword) {
        Optional<Paste> optionalPaste = pasteRepository.findByIdForUpdate(id);
        if (optionalPaste.isEmpty()) {
            return Optional.empty();
        }

        Paste paste = optionalPaste.get();
        if (paste.isExpired()) {
            pasteRepository.delete(paste);
            return Optional.empty();
        }

        String plainContent = paste.getContent();
        if (paste.isPasswordProtected()) {
            String trimmedPassword = rawPassword != null ? rawPassword.trim() : "";
            if (trimmedPassword.isEmpty() || !passwordEncoder.matches(trimmedPassword, paste.getPasswordHash())) {
                throw new IllegalArgumentException("Password required for raw content");
            }
            if (paste.isEncrypted()) {
                plainContent = encryptionService.decrypt(paste.getContent(), trimmedPassword);
            }
        }

        getAndAccessPaste(paste, plainContent);
        return Optional.of(plainContent);
    }

    @Transactional
    public int cleanupExpiredPastes() {
        LocalDateTime now = LocalDateTime.now();
        int timeExpired = pasteRepository.deleteByExpiresAtBefore(now);
        int burnedExpired = pasteRepository.deleteBurnedPastes();
        return timeExpired + burnedExpired;
    }

    private PasteResponse getAndAccessPaste(Paste paste, String plainContent) {
        paste.incrementViewCount();
        PasteResponse response = mapToResponse(paste, plainContent);
        if (paste.isBurnOnRead() && paste.getRemainingViews() != null && paste.getRemainingViews() <= 0) {
            pasteRepository.delete(paste); // Atomic burn-on-read deletion under row lock
        } else {
            pasteRepository.save(paste);
        }
        return response;
    }

    private PasteResponse mapToResponse(Paste paste, String contentToExpose) {
        PasteResponse response = new PasteResponse();
        response.setId(paste.getId());
        response.setTitle(paste.getTitle());
        response.setContent(contentToExpose);
        response.setLanguage(paste.getLanguage());
        response.setCreatedAt(paste.getCreatedAt());
        response.setExpiresAt(paste.getExpiresAt());
        response.setBurnOnRead(paste.isBurnOnRead());
        response.setRemainingViews(paste.getRemainingViews());
        response.setPasswordProtected(paste.isPasswordProtected());
        response.setViewCount(paste.getViewCount());
        return response;
    }

    private String generateUniqueId() {
        String id;
        do {
            StringBuilder sb = new StringBuilder(8);
            for (int i = 0; i < 8; i++) {
                sb.append(CHARACTERS.charAt(RANDOM.nextInt(CHARACTERS.length())));
            }
            id = sb.toString();
        } while (pasteRepository.existsById(id));
        return id;
    }
}
