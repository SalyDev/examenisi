package com.example.examenisi.service;

import com.example.examenisi.dto.request.LoginRequest;
import com.example.examenisi.dto.request.RegisterRequest;
import com.example.examenisi.dto.response.AuthResponse;
import com.example.examenisi.dto.response.UserResponse;
import com.example.examenisi.entity.Role;
import com.example.examenisi.entity.User;
import com.example.examenisi.exception.EmailAlreadyExistsException;
import com.example.examenisi.repository.UserRepository;
import com.example.examenisi.security.JwtService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    public UserResponse register(RegisterRequest request) {
        // Rôle interdit à l'inscription publique
        if (request.getRole() != null) {
            throw new IllegalArgumentException("Le champ role n'est pas autorisé à l'inscription");
        }

        // Validation basique
        validateName(request.getName());
        validateEmail(request.getEmail());
        validatePassword(request.getPassword());

        String email = request.getEmail().trim().toLowerCase();

        if (userRepository.existsByEmail(email)) {
            throw new EmailAlreadyExistsException("Cet email est déjà utilisé");
        }

        User user = new User();
        user.setName(request.getName().trim());
        user.setEmail(email);
        user.setPassword(passwordEncoder.encode(request.getPassword()));
        user.setRole(Role.USER);

        user = userRepository.save(user);
        return toResponse(user);
    }

    public AuthResponse login(LoginRequest request) {
        if (request.getEmail() == null || request.getPassword() == null) {
            throw new IllegalArgumentException("Email et mot de passe requis");
        }

        String email = request.getEmail().trim().toLowerCase();

        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new RuntimeException("Identifiants incorrects"));

        if (!passwordEncoder.matches(request.getPassword(), user.getPassword())) {
            throw new RuntimeException("Identifiants incorrects");
        }

        String token = jwtService.generateToken(user.getId());
        return new AuthResponse(token, jwtService.getTtlSeconds());
    }

    public UserResponse toResponse(User user) {
        UserResponse response = new UserResponse();
        response.setId(user.getId());
        response.setName(user.getName());
        response.setEmail(user.getEmail());
        response.setRole(user.getRole().name());
        return response;
    }

    private void validateName(String name) {
        if (name == null || name.trim().isEmpty()) {
            throw new IllegalArgumentException("Le nom est obligatoire");
        }
        String trimmed = name.trim();
        if (trimmed.length() < 2 || trimmed.length() > 100) {
            throw new IllegalArgumentException("Le nom doit contenir entre 2 et 100 caractères");
        }
    }

    private void validateEmail(String email) {
        if (email == null || email.trim().isEmpty()) {
            throw new IllegalArgumentException("L'email est obligatoire");
        }
        String trimmed = email.trim().toLowerCase();
        if (trimmed.length() > 254) {
            throw new IllegalArgumentException("L'email ne doit pas dépasser 254 caractères");
        }
        if (!trimmed.matches("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$")) {
            throw new IllegalArgumentException("Format d'email invalide");
        }
    }

    private void validatePassword(String password) {
        if (password == null) {
            throw new IllegalArgumentException("Le mot de passe est obligatoire");
        }
        if (password.length() < 8) {
            throw new IllegalArgumentException("Le mot de passe doit contenir au moins 8 caractères");
        }
        if (password.length() > 72) {
            throw new IllegalArgumentException("Le mot de passe ne doit pas dépasser 72 caractères");
        }
    }
}