package com.snappaste.controller;

import com.snappaste.dto.CreatePasteRequest;
import com.snappaste.dto.PasteResponse;
import com.snappaste.dto.UnlockPasteRequest;
import com.snappaste.service.PasteService;
import jakarta.validation.Valid;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/pastes")
public class PasteController {

    private final PasteService pasteService;

    public PasteController(PasteService pasteService) {
        this.pasteService = pasteService;
    }

    @PostMapping
    public ResponseEntity<?> createPaste(@Valid @RequestBody CreatePasteRequest request) {
        try {
            PasteResponse response = pasteService.createPaste(request);
            return ResponseEntity.status(HttpStatus.CREATED).body(response);
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(Map.of("error", e.getMessage()));
        }
    }

    @GetMapping("/{id}")
    public ResponseEntity<?> getPaste(@PathVariable String id) {
        return pasteService.getPasteMetadata(id)
                .<ResponseEntity<?>>map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.status(HttpStatus.NOT_FOUND)
                        .body(Map.of("error", "Paste not found or has expired")));
    }

    @PostMapping("/{id}/unlock")
    public ResponseEntity<?> unlockPaste(@PathVariable String id, @Valid @RequestBody UnlockPasteRequest request) {
        try {
            return pasteService.unlockPaste(id, request.getPassword())
                    .<ResponseEntity<?>>map(ResponseEntity::ok)
                    .orElseGet(() -> ResponseEntity.status(HttpStatus.NOT_FOUND)
                            .body(Map.of("error", "Paste not found or has expired")));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of("error", e.getMessage()));
        }
    }

    @GetMapping("/{id}/raw")
    public ResponseEntity<String> getRawContent(@PathVariable String id, @RequestParam(required = false) String password) {
        try {
            return pasteService.getRawContent(id, password)
                    .map(content -> ResponseEntity.ok()
                            .header(HttpHeaders.CONTENT_TYPE, MediaType.TEXT_PLAIN_VALUE + "; charset=UTF-8")
                            .body(content))
                    .orElseGet(() -> ResponseEntity.status(HttpStatus.NOT_FOUND)
                            .body("Error 404: Paste not found or expired"));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body("Error 401: " + e.getMessage());
        }
    }
}
