package com.banking.ledger.account;

import com.banking.ledger.account.dto.AuthRequest;
import com.banking.ledger.account.dto.AuthResponse;
import com.banking.ledger.account.dto.RegisterRequest;
import com.banking.ledger.account.security.JwtTokenProvider;
import com.banking.ledger.account.service.AuthService;
import com.banking.ledger.common.enums.UserRole;
import io.jsonwebtoken.Claims;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
@ActiveProfiles("test")
class AuthServiceIntegrationTest {

    @Autowired
    private AuthService authService;

    @Autowired
    private JwtTokenProvider jwtTokenProvider;

    @Test
    @DisplayName("Should successfully register a new user and login with BCrypt and JWT")
    void testRegisterAndLogin() {
        String username = "charlie_" + System.currentTimeMillis();
        String email = username + "@prismledger.com";

        RegisterRequest regReq = RegisterRequest.builder()
                .username(username)
                .email(email)
                .password("superSecret123!")
                .fullName("Charlie Davis")
                .role(UserRole.ROLE_CUSTOMER)
                .build();

        AuthResponse regRes = authService.register(regReq);
        assertThat(regRes).isNotNull();
        assertThat(regRes.getToken()).isNotEmpty();
        assertThat(regRes.getUsername()).isEqualTo(username);

        // Verify JWT token claims
        Claims claims = jwtTokenProvider.getClaimsFromToken(regRes.getToken());
        assertThat(claims.get("username")).isEqualTo(username);
        assertThat(claims.get("role")).isEqualTo("ROLE_CUSTOMER");

        // Login with credentials
        AuthRequest loginReq = AuthRequest.builder()
                .username(username)
                .password("superSecret123!")
                .build();

        AuthResponse loginRes = authService.login(loginReq);
        assertThat(loginRes).isNotNull();
        assertThat(loginRes.getToken()).isNotEmpty();
        assertThat(loginRes.getUserId()).isEqualTo(regRes.getUserId());
    }

    @Test
    @DisplayName("Should reject login with invalid password")
    void testInvalidPasswordLogin() {
        String username = "diana_" + System.currentTimeMillis();
        String email = username + "@prismledger.com";

        authService.register(RegisterRequest.builder()
                .username(username)
                .email(email)
                .password("correctPassword")
                .fullName("Diana Prince")
                .role(UserRole.ROLE_CUSTOMER)
                .build());

        AuthRequest wrongPass = AuthRequest.builder()
                .username(username)
                .password("wrongPassword")
                .build();

        assertThatThrownBy(() -> authService.login(wrongPass))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Invalid username or password");
    }
}
