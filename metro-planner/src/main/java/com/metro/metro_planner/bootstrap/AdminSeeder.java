package com.metro.metro_planner.bootstrap;

import com.metro.metro_planner.domain.AppUser;
import com.metro.metro_planner.repository.AppUserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

@Component
public class AdminSeeder implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(AdminSeeder.class);

    private final AppUserRepository userRepo;
    private final PasswordEncoder passwordEncoder;

    public AdminSeeder(AppUserRepository userRepo, PasswordEncoder passwordEncoder) {
        this.userRepo = userRepo;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    public void run(String... args) {
        String email = System.getProperty("ADMIN_EMAIL");
        String password = System.getProperty("ADMIN_PASSWORD");

        if (email == null || email.isBlank() || password == null || password.isBlank()) {
            log.warn("ADMIN_EMAIL or ADMIN_PASSWORD not set; skipping admin seed");
            return;
        }
        if (userRepo.findByEmail(email).isPresent()) {
            log.info("Admin already exists: {}", email);
            return;
        }
        userRepo.save(new AppUser(email, passwordEncoder.encode(password), AppUser.Role.ADMIN));
        log.info("Admin seeded: {}", email);
    }
}