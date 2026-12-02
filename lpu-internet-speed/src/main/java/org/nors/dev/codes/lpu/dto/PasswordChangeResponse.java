package org.nors.dev.codes.lpu.dto;

public record PasswordChangeResponse(
        String token,
        String tokenType,
        long expiresInMs
) {
}
