package com.campusfind.security;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TokenRevocationServiceTest {
    @Mock
    private RevokedTokenRepository revokedTokenRepository;

    @InjectMocks
    private TokenRevocationService tokenRevocationService;

    @Test
    void revokePersistsOnlyUnexpiredTokensAndPrunesOldRows() {
        long expiresAt = Instant.now().getEpochSecond() + 600;

        tokenRevocationService.revoke("token-jti", expiresAt);

        verify(revokedTokenRepository).deleteByExpiresAtEpochSecondsLessThanEqual(anyLong());
        ArgumentCaptor<RevokedToken> savedToken = ArgumentCaptor.forClass(RevokedToken.class);
        verify(revokedTokenRepository).save(savedToken.capture());
        assertEquals("token-jti", savedToken.getValue().getTokenKey());
        assertEquals(expiresAt, savedToken.getValue().getExpiresAtEpochSeconds());
    }

    @Test
    void revokeIgnoresBlankAndExpiredTokens() {
        tokenRevocationService.revoke(" ", Instant.now().getEpochSecond() + 100);
        tokenRevocationService.revoke("expired-token", Instant.now().getEpochSecond() - 1);

        verify(revokedTokenRepository).deleteByExpiresAtEpochSecondsLessThanEqual(anyLong());
        verify(revokedTokenRepository, never()).save(org.mockito.ArgumentMatchers.any());
    }

    @Test
    void isRevokedUsesExpirationAwarePersistentLookup() {
        when(revokedTokenRepository.existsByTokenKeyAndExpiresAtEpochSecondsGreaterThan(eq("token-jti"), anyLong()))
                .thenReturn(true);

        assertTrue(tokenRevocationService.isRevoked("token-jti"));
        verify(revokedTokenRepository).existsByTokenKeyAndExpiresAtEpochSecondsGreaterThan(eq("token-jti"), anyLong());
    }

    @Test
    void blankTokenKeyIsNotRevoked() {
        assertFalse(tokenRevocationService.isRevoked(" "));
        verify(revokedTokenRepository, never())
                .existsByTokenKeyAndExpiresAtEpochSecondsGreaterThan(org.mockito.ArgumentMatchers.anyString(), anyLong());
    }
}
