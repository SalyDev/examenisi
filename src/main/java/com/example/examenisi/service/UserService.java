package com.example.examenisi.service;

import com.example.examenisi.dto.request.UserRequest;
import com.example.examenisi.dto.response.UserResponse;
import com.example.examenisi.entity.Role;
import com.example.examenisi.entity.User;
import com.example.examenisi.exception.EmailAlreadyExistsException;
import com.example.examenisi.exception.ResourceNotFoundException;
import com.example.examenisi.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class UserService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthService authService;

    public List<UserResponse> findAll() {
        return userRepository.findAll()
                .stream()
                .map(authService::toResponse)
                .toList();
    }

    public UserResponse findById(Long id) {
        User user = userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Utilisateur non trouvé"));
        return authService.toResponse(user);
    }

    public UserResponse create(UserRequest request) {
        validateUserRequest(request, true);

        String email = request.getEmail().trim().toLowerCase();
        if (userRepository.existsByEmail(email)) {
            throw new EmailAlreadyExistsException("Cet email est déjà utilisé");
        }

        Role role;
        try {
            role = Role.valueOf(request.getRole().toUpperCase());
        } catch (Exception e) {
            throw new IllegalArgumentException("Rôle invalide : USER ou ADMIN attendu");
        }

        User user = new User();
        user.setName(request.getName().trim());
        user.setEmail(email);
        user.setPassword(passwordEncoder.encode(request.getPassword()));
        user.setRole(role);

        return authService.toResponse(userRepository.save(user));
    }

    public UserResponse update(Long id, UserRequest request) {
        User user = userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Utilisateur non trouvé"));

        validateUserRequest(request, false);

        String email = request.getEmail().trim().toLowerCase();

        // Vérifie email unique sauf pour le même utilisateur
        userRepository.findByEmail(email).ifPresent(existing -> {
            if (!existing.getId().equals(id)) {
                throw new EmailAlreadyExistsException("Cet email est déjà utilisé");
            }
        });

        Role role;
        try {
            role = Role.valueOf(request.getRole().toUpperCase());
        } catch (Exception e) {
            throw new IllegalArgumentException("Rôle invalide : USER ou ADMIN attendu");
        }

        user.setName(request.getName().trim());
        user.setEmail(email);
        user.setRole(role);

        // Password optionnel sur PUT
        if (request.getPassword() != null) {
            if (request.getPassword().length() < 8 || request.getPassword().length() > 72) {
                throw new IllegalArgumentException("Le mot de passe doit contenir entre 8 et 72 caractères");
            }
            user.setPassword(passwordEncoder.encode(request.getPassword()));
        }

        return authService.toResponse(userRepository.save(user));
    }

    public void delete(Long id) {
        if (!userRepository.existsById(id)) {
            throw new ResourceNotFoundException("Utilisateur non trouvé");
        }
        userRepository.deleteById(id);
    }

    private void validateUserRequest(UserRequest request, boolean isCreate) {
        if (request.getName() == null || request.getName().trim().isEmpty()) {
            throw new IllegalArgumentException("Le nom est obligatoire");
        }
        String trimmed = request.getName().trim();
        if (trimmed.length() < 2 || trimmed.length() > 100) {
            throw new IllegalArgumentException("Le nom doit contenir entre 2 et 100 caractères");
        }
        if (request.getEmail() == null || request.getEmail().trim().isEmpty()) {
            throw new IllegalArgumentException("L'email est obligatoire");
        }
        if (request.getRole() == null || request.getRole().trim().isEmpty()) {
            throw new IllegalArgumentException("Le rôle est obligatoire");
        }
        if (isCreate && (request.getPassword() == null || request.getPassword().isEmpty())) {
            throw new IllegalArgumentException("Le mot de passe est obligatoire");
        }
    }
}