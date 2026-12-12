package com.archivemind.web;

import com.archivemind.config.JwtService;
import com.archivemind.domain.AppUser;
import com.archivemind.repo.AppUserRepository;
import com.archivemind.service.AuditService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.constraints.NotBlank;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.LinkedHashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    public record LoginRequest(@NotBlank String username, @NotBlank String password) {}

    private final AppUserRepository userRepo;
    private final PasswordEncoder encoder;
    private final JwtService jwtService;
    private final AuditService audit;

    public AuthController(AppUserRepository userRepo, PasswordEncoder encoder,
                          JwtService jwtService, AuditService audit) {
        this.userRepo = userRepo;
        this.encoder = encoder;
        this.jwtService = jwtService;
        this.audit = audit;
    }

    @PostMapping("/login")
    public Map<String, Object> login(@RequestBody LoginRequest req, HttpServletRequest http) {
        AppUser user = userRepo.findByUsername(req.username()).orElse(null);
        if (user == null || !user.isEnabled() || !encoder.matches(req.password(), user.getPasswordHash())) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid username or password");
        }
        String token = jwtService.generate(user.getUsername(), user.getRole().name());
        audit.log(user.getUsername(), "LOGIN", "AppUser", user.getId(), "Successful login", http.getRemoteAddr());
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("token", token);
        out.put("tokenType", "Bearer");
        out.put("role", user.getRole().name());
        out.put("user", Mapper.user(user));
        return out;
    }

    @GetMapping("/me")
    public Map<String, Object> me(Authentication auth) {
        AppUser user = userRepo.findByUsername(auth.getName())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Unknown user"));
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("user", Mapper.user(user));
        out.put("role", user.getRole().name());
        out.put("authorities", auth.getAuthorities().stream().map(Object::toString).toList());
        return out;
    }
}
