package com.metro.metro_planner.web;

import com.metro.metro_planner.domain.AppUser;
import com.metro.metro_planner.repository.AppUserRepository;
import com.metro.metro_planner.security.JwtService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AppUserRepository userRepo;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    public AuthController(AppUserRepository userRepo,
                          PasswordEncoder passwordEncoder,
                          JwtService jwtService) {
        this.userRepo = userRepo;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
    }

    @PostMapping("/register")
    public ResponseEntity<UserDto> register(@Valid @RequestBody RegisterRequest req) {
    	String email = req.email().trim().toLowerCase(java.util.Locale.ROOT);
    	String rawPassword = req.password();
    	if (rawPassword.getBytes(java.nio.charset.StandardCharsets.UTF_8).length > 72) {
    	    throw new org.springframework.web.server.ResponseStatusException(
    	            HttpStatus.BAD_REQUEST, "Password exceeds 72 bytes (UTF-8)");
    	}
        if (userRepo.findByEmail(email).isPresent()) {
            return ResponseEntity.status(HttpStatus.CONFLICT).build();
        }
        AppUser saved = userRepo.save(new AppUser(
                email,
                passwordEncoder.encode(rawPassword),
                AppUser.Role.PASSENGER
        ));
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(new UserDto(saved.getId(), saved.getEmail(), saved.getRole().name()));
    }

    @PostMapping("/login")
    public ResponseEntity<AuthResponse> login(@Valid @RequestBody LoginRequest req) {
    	String email = req.email().trim().toLowerCase(java.util.Locale.ROOT);
        return userRepo.findByEmail(email)
                .filter(u -> passwordEncoder.matches(req.password(), u.getPasswordHash()))
                .map(u -> {
                    UserDetails details = org.springframework.security.core.userdetails.User
                            .withUsername(u.getEmail())
                            .password(u.getPasswordHash())
                            .authorities("ROLE_" + u.getRole().name())
                            .build();
                    String token = jwtService.generateToken(details);
                    return ResponseEntity.ok(new AuthResponse(token, u.getEmail(), u.getRole().name()));
                })
                .orElse(ResponseEntity.status(HttpStatus.UNAUTHORIZED).build());
    }

    @GetMapping("/me")
    public ResponseEntity<UserDto> me(@AuthenticationPrincipal UserDetails userDetails) {
        if (userDetails == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }
        return userRepo.findByEmail(userDetails.getUsername())
                .map(u -> ResponseEntity.ok(new UserDto(u.getId(), u.getEmail(), u.getRole().name())))
                .orElse(ResponseEntity.status(HttpStatus.UNAUTHORIZED).build());
    }
}