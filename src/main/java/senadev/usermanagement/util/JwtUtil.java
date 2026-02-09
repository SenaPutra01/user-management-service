package senadev.usermanagement.util;

import com.auth0.jwt.JWT;
import com.auth0.jwt.algorithms.Algorithm;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import senadev.usermanagement.entity.User;

import java.util.Date;

@Component
public class JwtUtil {

    @Value("${jwt.secret:change_this_secret_to_a_strong_value}")
    private String secret;

    @Value("${jwt.access-token.expiration:3600000}")
    private long expiration;

    public String generate(User user) {
        Algorithm alg = Algorithm.HMAC256(secret);
        Date now = new Date();
        Date exp = new Date(now.getTime() + expiration);

        return JWT.create()
                .withSubject(user.getId().toString())
                .withClaim("role", user.getRole().getRoleName())
                .withIssuedAt(now)
                .withExpiresAt(exp)
                .sign(alg);
    }
}
