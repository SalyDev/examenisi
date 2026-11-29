package com.example.examenisi.config;

import com.example.examenisi.entity.Role;
import com.example.examenisi.entity.User;
import com.example.examenisi.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@Profile("bootstrap")
@RequiredArgsConstructor
public class BootstrapConfig implements ApplicationRunner {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    @Override
    public void run(ApplicationArguments args) {
        String name = System.getenv("BOOTSTRAP_ADMIN_NAME");
        String email = System.getenv("BOOTSTRAP_ADMIN_EMAIL");
        String password = System.getenv("BOOTSTRAP_ADMIN_PASSWORD");

        if (name == null || email == null || password == null) {
            log.error("Variables BOOTSTRAP_ADMIN_NAME, BOOTSTRAP_ADMIN_EMAIL et BOOTSTRAP_ADMIN_PASSWORD requises");
            System.exit(1);
        }

        String normalizedEmail = email.trim().toLowerCase();

        boolean adminExists = userRepository.findAll()
                .stream()
                .anyMatch(u -> u.getRole() == Role.ADMIN);

        if (adminExists) {
            log.info("Un ADMIN existe déjà. Aucune modification effectuée.");
            System.exit(0);
        }

        if (userRepository.existsByEmail(normalizedEmail)) {
            log.error("Email {} déjà utilisé par un autre compte. Initialisation annulée.", normalizedEmail);
            System.exit(1);
        }

        User admin = new User();
        admin.setName(name.trim());
        admin.setEmail(normalizedEmail);
        admin.setPassword(passwordEncoder.encode(password));
        admin.setRole(Role.ADMIN);

        userRepository.save(admin);
        log.info("Compte ADMIN créé avec succès pour {}", normalizedEmail);
        System.exit(0);
    }
}