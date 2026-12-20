package pe.com.peruapps.house_bills_be.domain.vo;

import java.time.Instant;

/** Tokens returned after a successful login or refresh. The refresh token is the raw secret. */
public record AuthTokens(AccessToken accessToken, String refreshToken, Instant refreshTokenExpiresAt) {}
