package senadev.usermanagement.service;

import com.auth0.jwt.JWT;
import com.auth0.jwt.algorithms.Algorithm;
import com.auth0.jwt.exceptions.JWTVerificationException;
import com.auth0.jwt.interfaces.DecodedJWT;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import senadev.usermanagement.entity.User;

import java.time.Duration;
import java.util.Date;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class TokenService {
    private final StringRedisTemplate redis;

    @Value("${jwt.secret}")
    private String secret;

    @Value("${jwt.access-token.expiration:86400000}")
    private long accessTokenExpiration;

    @Value("${jwt.refresh-token.expiration:604800000}")
    private long refreshTokenExpiration;

    public TokenPair generateTokenPair(User user) {
        Algorithm algorithm = Algorithm.HMAC256(secret);
        Date now = new Date();

        Date accessExp = new Date(now.getTime() + accessTokenExpiration);
        String accessToken = JWT.create()
                .withSubject(user.getId().toString())
                .withClaim("role", user.getRole().getRoleName())
                .withClaim("type", "access")
                .withIssuedAt(now)
                .withExpiresAt(accessExp)
                .sign(algorithm);

        Date refreshExp = new Date(now.getTime() + refreshTokenExpiration);
        String refreshToken = JWT.create()
                .withSubject(user.getId().toString())
                .withClaim("role", user.getRole().getRoleName())
                .withClaim("type", "refresh")
                .withIssuedAt(now)
                .withExpiresAt(refreshExp)
                .sign(algorithm);

        String accessKey = "ACCESS_TOKEN:" + user.getId();
        String refreshKey = "REFRESH_TOKEN:" + user.getId();

        redis.opsForValue().set(accessKey, accessToken, Duration.ofMillis(accessTokenExpiration));
        redis.opsForValue().set(refreshKey, refreshToken, Duration.ofMillis(refreshTokenExpiration));

        System.out.println("[TokenService] Generated token pair for user " + user.getId());
        return new TokenPair(accessToken, refreshToken, accessTokenExpiration, refreshTokenExpiration);
    }

    public DecodedJWT validateAccessToken(String token) throws JWTVerificationException {
        Algorithm algorithm = Algorithm.HMAC256(secret);
        DecodedJWT decoded = JWT.require(algorithm).build().verify(token);

        String type = decoded.getClaim("type").asString();
        if (!"access".equals(type)) {
            throw new JWTVerificationException("Invalid token type: " + type);
        }
        return decoded;
    }

    public TokenPair refreshTokens(String refreshToken, User user) throws JWTVerificationException {
        Algorithm algorithm = Algorithm.HMAC256(secret);
        DecodedJWT decoded = JWT.require(algorithm).build().verify(refreshToken);

        String type = decoded.getClaim("type").asString();
        if (!"refresh".equals(type)) {
            throw new JWTVerificationException("Invalid token type: " + type);
        }

        invalidateTokens(UUID.fromString(decoded.getSubject()));

        return generateTokenPair(user);
    }

    public boolean isTokenValid(String token, String userId) {
        try {
            String accessKey = "ACCESS_TOKEN:" + userId;
            String cachedToken = redis.opsForValue().get(accessKey);
            return cachedToken != null && cachedToken.equals(token);
        } catch (Exception e) {
            System.out.println("[TokenService] Token validation check failed: " + e.getMessage());
            return false;
        }
    }

    public void invalidateTokens(UUID userId) {
        redis.delete("ACCESS_TOKEN:" + userId);
        redis.delete("REFRESH_TOKEN:" + userId);
        System.out.println("[TokenService] Invalidated tokens for user " + userId);
    }

    public static class TokenPair {
        public final String accessToken;
        public final String refreshToken;
        public final long accessTokenExpiration;
        public final long refreshTokenExpiration;

        public TokenPair(String accessToken, String refreshToken, long accessTokenExpiration,
                long refreshTokenExpiration) {
            this.accessToken = accessToken;
            this.refreshToken = refreshToken;
            this.accessTokenExpiration = accessTokenExpiration;
            this.refreshTokenExpiration = refreshTokenExpiration;
        }
    }
}
