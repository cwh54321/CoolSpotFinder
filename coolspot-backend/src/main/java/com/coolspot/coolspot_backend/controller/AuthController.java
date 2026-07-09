package com.coolspot.coolspot_backend.controller;

import com.coolspot.coolspot_backend.dto.LoginRequest;
import com.coolspot.coolspot_backend.dto.LoginResponse;
import com.coolspot.coolspot_backend.entity.Admin;
import com.coolspot.coolspot_backend.repository.AdminRepository;
import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.regex.Pattern;

@RestController
@CrossOrigin(origins = "*")
@RequestMapping("/auth")
public class AuthController {

    private static final Pattern EMAIL_PATTERN =
            Pattern.compile("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$");

    private final AdminRepository adminRepository;
    private final PasswordEncoder passwordEncoder;

    public AuthController(AdminRepository adminRepository, PasswordEncoder passwordEncoder) {
        this.adminRepository = adminRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @PostMapping("/login")
    public ResponseEntity<?> login(@RequestBody LoginRequest request) {
        String email = request.getEmail();
        String password = request.getPassword();

        if (email == null || !EMAIL_PATTERN.matcher(email).matches()) {
            return errorResponse("올바른 이메일 형식을 입력해주세요");
        }
        if (password == null || password.length() < 4) {
            return errorResponse("비밀번호는 4자 이상이어야 합니다");
        }

        String token = UUID.randomUUID().toString();
        return ResponseEntity.ok(new LoginResponse(token, "user"));
    }

    @PostMapping("/admin-login")
    public ResponseEntity<?> adminLogin(@RequestBody LoginRequest request) {
        String email = request.getEmail();
        String password = request.getPassword();

        Optional<Admin> adminOpt = adminRepository.findByEmail(email);

        if (adminOpt.isEmpty() || !passwordEncoder.matches(password, adminOpt.get().getPasswordHash())) {
            Map<String, String> error = new HashMap<>();
            error.put("error_code", "INVALID_CREDENTIALS");
            error.put("message", "이메일 또는 비밀번호가 올바르지 않습니다");
            return ResponseEntity.status(401).body(error);
        }

        String token = UUID.randomUUID().toString();
        return ResponseEntity.ok(new LoginResponse(token, "admin"));
    }

    private ResponseEntity<?> errorResponse(String message) {
        Map<String, String> error = new HashMap<>();
        error.put("error_code", "INVALID_INPUT");
        error.put("message", message);
        return ResponseEntity.badRequest().body(error);
    }
}