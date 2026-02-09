package senadev.usermanagement.config;

import com.auth0.jwt.exceptions.JWTVerificationException;
import com.auth0.jwt.interfaces.DecodedJWT;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.web.filter.OncePerRequestFilter;
import senadev.usermanagement.service.TokenService;

import java.io.IOException;
import java.util.Collections;

public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private final String secret;
    private final StringRedisTemplate redis;
    private final TokenService tokenService;

    public JwtAuthenticationFilter(String secret, StringRedisTemplate redis, TokenService tokenService) {
        this.secret = secret;
        this.redis = redis;
        this.tokenService = tokenService;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {

        String authHeader = request.getHeader("Authorization");
        System.out.println("[JWT Filter] Auth Header: " + authHeader);

        if (authHeader != null && authHeader.startsWith("Bearer ")) {
            String token = authHeader.substring(7);
            System.out.println(
                    "[JWT Filter] Token received: " + token.substring(0, Math.min(50, token.length())) + "...");
            try {

                DecodedJWT decoded = tokenService.validateAccessToken(token);
                String userId = decoded.getSubject();
                String role = decoded.getClaim("role").asString();

                System.out.println("[JWT Filter] Token verified! User: " + userId + ", Role: " + role);

                String redisKey = "ACCESS_TOKEN:" + userId;
                String cachedToken = null;
                try {
                    cachedToken = redis.opsForValue().get(redisKey);
                } catch (Exception e) {
                    System.out.println("[JWT Filter] Redis lookup failed: " + e.getMessage());
                }

                if (cachedToken == null || !cachedToken.equals(token)) {
                    System.out.println("[JWT Filter] Token not found or mismatch in Redis for user " + userId);
                    response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
                    response.getWriter().write("Invalid or expired token");
                    return;
                }

                var authorities = Collections.singleton(new SimpleGrantedAuthority("ROLE_" + role));
                var auth = new UsernamePasswordAuthenticationToken(userId, null, authorities);

                SecurityContextHolder.getContext().setAuthentication(auth);
                System.out.println("[JWT Filter] Authentication set in SecurityContext");
            } catch (JWTVerificationException e) {
                System.out.println("[JWT Filter] JWT Verification failed: " + e.getMessage());
                e.printStackTrace();
            }
        } else {
            System.out.println("[JWT Filter] No Bearer token found");
        }

        filterChain.doFilter(request, response);
    }
}
