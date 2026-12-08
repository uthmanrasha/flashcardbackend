package com.flashlearn.backend;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.*;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
import java.util.Locale;

@RestController
@RequestMapping("/auth")
public class AuthController {

    private final AppUserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtEncoder jwtEncoder;

    public AuthController(
            AppUserRepository userRepository,
            PasswordEncoder passwordEncoder,
            JwtEncoder jwtEncoder
    ) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtEncoder = jwtEncoder;
    }

    @PostMapping("/register")
    public ResponseEntity<?> register(@RequestBody AuthRequest request) {
        if (request.email() == null || request.password() == null) {
            return ResponseEntity.badRequest().body("E-Mail und Passwort sind erforderlich.");
        }

        String email = request.email().trim().toLowerCase(Locale.ROOT);
        String password = request.password();

        if (!email.matches("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$")) {
            return ResponseEntity.badRequest().body("Bitte gib eine gültige E-Mail-Adresse ein.");
        }

        if (password.length() < 8) {
            return ResponseEntity.badRequest().body("Das Passwort muss mindestens 8 Zeichen haben.");
        }

        if (userRepository.existsByEmailIgnoreCase(email)) {
            return ResponseEntity.status(HttpStatus.CONFLICT)
                    .body("Für diese E-Mail-Adresse gibt es bereits ein Konto.");
        }

        AppUser user = new AppUser();
        user.setEmail(email);
        user.setPasswordHash(passwordEncoder.encode(password));

        AppUser savedUser = userRepository.save(user);
        return ResponseEntity.status(HttpStatus.CREATED).body(createAuthResponse(savedUser));
    }

    @PostMapping("/login")
    public ResponseEntity<?> login(@RequestBody AuthRequest request) {
        if (request.email() == null || request.password() == null) {
            return ResponseEntity.badRequest().body("E-Mail und Passwort sind erforderlich.");
        }

        String email = request.email().trim().toLowerCase(Locale.ROOT);

        AppUser user = userRepository.findByEmailIgnoreCase(email).orElse(null);

        if (user == null || !passwordEncoder.matches(
                request.password(),
                user.getPasswordHash()
        )) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body("E-Mail oder Passwort ist falsch.");
        }

        return ResponseEntity.ok(createAuthResponse(user));
    }

    private AuthResponse createAuthResponse(AppUser user) {
        Instant now = Instant.now();

        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer("flashlearn")
                .issuedAt(now)
                .expiresAt(now.plusSeconds(60 * 60 * 24))
                .subject(user.getId().toString())
                .claim("email", user.getEmail())
                .build();

        JwsHeader header = JwsHeader.with(MacAlgorithm.HS256).build();
        String token = jwtEncoder
                .encode(JwtEncoderParameters.from(header, claims))
                .getTokenValue();

        return new AuthResponse(token, user.getId(), user.getEmail());
    }

    public record AuthRequest(String email, String password) {
    }

    public record AuthResponse(String token, Long userId, String email) {
    }
}
