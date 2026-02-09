package senadev.usermanagement.util;

import com.auth0.jwt.JWT;
import com.auth0.jwt.algorithms.Algorithm;
import com.auth0.jwt.interfaces.DecodedJWT;
import org.junit.jupiter.api.Test;
import senadev.usermanagement.entity.Role;
import senadev.usermanagement.entity.User;

import java.lang.reflect.Field;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

public class JwtUtilTest {

    @Test
    public void generateToken_shouldContainSubjectAndRoleClaim() throws Exception {
        JwtUtil jwtUtil = new JwtUtil();

        Field secretField = JwtUtil.class.getDeclaredField("secret");
        secretField.setAccessible(true);
        secretField.set(jwtUtil, "test-secret-123");

        Field expField = JwtUtil.class.getDeclaredField("expiration");
        expField.setAccessible(true);
        expField.setLong(jwtUtil, 24 * 60 * 60 * 1000L);

        Role role = new Role();
        role.setRoleName("ADMIN");

        User user = new User();
        user.setId(UUID.randomUUID());
        user.setRole(role);

        String token = jwtUtil.generate(user);

        assertNotNull(token);
        String[] parts = token.split("\\.");
        assertEquals(3, parts.length, "JWT should have 3 parts");

        Algorithm alg = Algorithm.HMAC256("test-secret-123");
        DecodedJWT decoded = JWT.require(alg).build().verify(token);

        assertEquals(user.getId().toString(), decoded.getSubject());
        assertEquals("ADMIN", decoded.getClaim("role").asString());
    }
}
