package com.example.examenisi;

import com.example.examenisi.dto.request.LoginRequest;
import com.example.examenisi.dto.request.RegisterRequest;
import com.example.examenisi.dto.response.AuthResponse;
import com.example.examenisi.dto.response.UserResponse;
import com.example.examenisi.entity.Role;
import com.example.examenisi.entity.User;
import com.example.examenisi.exception.EmailAlreadyExistsException;
import com.example.examenisi.repository.UserRepository;
import com.example.examenisi.security.JwtService;
import com.example.examenisi.service.AuthService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private JwtService jwtService;

    @InjectMocks
    private AuthService authService;

    private User user;

    @BeforeEach
    void setUp() {
        user = new User();
        user.setId(1L);
        user.setName("Test User");
        user.setEmail("user@test.com");
        user.setPassword("hashedpassword");
        user.setRole(Role.USER);
    }

    // --- INSCRIPTION ---

    @Test
    void register_valide_retourne_user() {
        RegisterRequest request = new RegisterRequest();
        request.setName("Test User");
        request.setEmail("user@test.com");
        request.setPassword("password123");

        when(userRepository.existsByEmail("user@test.com")).thenReturn(false);
        when(passwordEncoder.encode(any())).thenReturn("hashedpassword");
        when(userRepository.save(any())).thenReturn(user);

        UserResponse response = authService.register(request);

        assertEquals("Test User", response.getName());
        assertEquals("user@test.com", response.getEmail());
        assertEquals("USER", response.getRole());
    }

    @Test
    void register_avec_role_retourne_400() {
        RegisterRequest request = new RegisterRequest();
        request.setName("Test");
        request.setEmail("test@test.com");
        request.setPassword("password123");
        request.setRole("ADMIN");

        assertThrows(IllegalArgumentException.class, () -> authService.register(request));
    }

    @Test
    void register_email_deja_utilise_retourne_409() {
        RegisterRequest request = new RegisterRequest();
        request.setName("Test");
        request.setEmail("user@test.com");
        request.setPassword("password123");

        when(userRepository.existsByEmail("user@test.com")).thenReturn(true);

        assertThrows(EmailAlreadyExistsException.class, () -> authService.register(request));
    }

    @Test
    void register_nom_trop_court_retourne_400() {
        RegisterRequest request = new RegisterRequest();
        request.setName("A");
        request.setEmail("test@test.com");
        request.setPassword("password123");

        assertThrows(IllegalArgumentException.class, () -> authService.register(request));
    }

    @Test
    void register_password_trop_court_retourne_400() {
        RegisterRequest request = new RegisterRequest();
        request.setName("Test User");
        request.setEmail("test@test.com");
        request.setPassword("1234567");

        assertThrows(IllegalArgumentException.class, () -> authService.register(request));
    }

    @Test
    void register_email_normalise() {
        RegisterRequest request = new RegisterRequest();
        request.setName("Test User");
        request.setEmail("  USER@TEST.COM  ");
        request.setPassword("password123");

        when(userRepository.existsByEmail("user@test.com")).thenReturn(false);
        when(passwordEncoder.encode(any())).thenReturn("hashed");
        when(userRepository.save(any())).thenReturn(user);

        authService.register(request);

        verify(userRepository).existsByEmail("user@test.com");
    }

    // --- CONNEXION ---

    @Test
    void login_valide_retourne_token() {
        LoginRequest request = new LoginRequest();
        request.setEmail("user@test.com");
        request.setPassword("password123");

        when(userRepository.findByEmail("user@test.com")).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("password123", "hashedpassword")).thenReturn(true);
        when(jwtService.generateToken(1L)).thenReturn("token123");
        when(jwtService.getTtlSeconds()).thenReturn(900L);

        AuthResponse response = authService.login(request);

        assertEquals("token123", response.getAccessToken());
        assertEquals("Bearer", response.getTokenType());
        assertEquals(900L, response.getExpiresIn());
    }

    @Test
    void login_email_inconnu_retourne_401() {
        LoginRequest request = new LoginRequest();
        request.setEmail("inconnu@test.com");
        request.setPassword("password123");

        when(userRepository.findByEmail("inconnu@test.com")).thenReturn(Optional.empty());

        assertThrows(RuntimeException.class, () -> authService.login(request));
    }

    @Test
    void login_mauvais_password_retourne_401() {
        LoginRequest request = new LoginRequest();
        request.setEmail("user@test.com");
        request.setPassword("mauvais");

        when(userRepository.findByEmail("user@test.com")).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("mauvais", "hashedpassword")).thenReturn(false);

        assertThrows(RuntimeException.class, () -> authService.login(request));
    }
}