package senadev.usermanagement.service;

import com.auth0.jwt.exceptions.JWTVerificationException;

import org.springframework.stereotype.Service;
import lombok.RequiredArgsConstructor;
import senadev.usermanagement.entity.User;
import senadev.usermanagement.repository.UserRepository;
import senadev.usermanagement.util.Md5Util;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserRepository userRepository;
    private final TokenService tokenService;

    public TokenService.TokenPair login(String userName, String password) {
        String md5 = Md5Util.hash(password);

        User user = userRepository.findByUserNameWithRole(userName)
                .filter(u -> u.getPassword().equals(md5))
                .orElseThrow(() -> new RuntimeException("Invalid credentials"));

        System.out.println("[AuthService] Login successful for user: " + userName);
        return tokenService.generateTokenPair(user);
    }

    public TokenService.TokenPair refresh(String refreshToken, String userId) throws JWTVerificationException {
        User user = userRepository.findById(java.util.UUID.fromString(userId))
                .orElseThrow(() -> new RuntimeException("User not found"));
        return tokenService.refreshTokens(refreshToken, user);
    }
}
