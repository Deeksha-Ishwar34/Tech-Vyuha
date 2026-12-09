package com.smartdigitalnoc.auth;

import java.util.Locale;
import java.util.Map;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
public class StudentAuthController {
    private final StudentAccountRepository students;
    private final FacultyAccountRepository faculty;
    private final PasswordEncoder passwordEncoder;
    private final PortalLoginService loginService;

    public StudentAuthController(
            StudentAccountRepository students,
            FacultyAccountRepository faculty,
            PasswordEncoder passwordEncoder,
            PortalLoginService loginService) {
        this.students = students;
        this.faculty = faculty;
        this.passwordEncoder = passwordEncoder;
        this.loginService = loginService;
    }

    @GetMapping("/csrf")
    public Map<String, String> csrf(CsrfToken token) {
        return Map.of("token", token.getToken());
    }

    @GetMapping("/session")
    public Map<String, Object> session(Authentication authentication) {
        if (authentication == null || !authentication.isAuthenticated()) {
            return Map.of("authenticated", false);
        }
        if (authentication.getAuthorities().stream().anyMatch(authority -> authority.getAuthority().equals("ROLE_FACULTY"))) {
            return faculty.findByEmailIgnoreCase(authentication.getName())
                    .<Map<String, Object>>map(account -> Map.of(
                            "authenticated", true,
                            "name", account.getFullName(),
                            "email", account.getEmail(),
                            "role", "FACULTY"))
                    .orElseGet(() -> Map.of("authenticated", false));
        }
        return students.findByEmailIgnoreCase(authentication.getName())
                .<Map<String, Object>>map(student -> Map.of(
                        "authenticated", true,
                        "name", student.getFullName(),
                        "email", student.getEmail(),
                        "role", "STUDENT"))
                .orElseGet(() -> Map.of("authenticated", false));
    }

    @PostMapping("/signup")
    public ResponseEntity<?> signup(
            @Valid @RequestBody SignupRequest request,
            HttpServletRequest servletRequest,
            HttpServletResponse servletResponse) {
        String email = normalizeEmail(request.email());
        if (students.existsByEmailIgnoreCase(email) || faculty.existsByEmailIgnoreCase(email)) {
            return ResponseEntity.status(HttpStatus.CONFLICT)
                    .body(Map.of("error", "An account with this email already exists. Sign in instead."));
        }

        StudentAccount student = new StudentAccount(
                request.name().trim(), email, passwordEncoder.encode(request.password()));
        try {
            students.saveAndFlush(student);
        } catch (DataIntegrityViolationException duplicateEmail) {
            return ResponseEntity.status(HttpStatus.CONFLICT)
                    .body(Map.of("error", "An account with this email already exists. Sign in instead."));
        }
        return loginService.authenticate(email, request.password(), request.remember(), "ROLE_STUDENT", HttpStatus.CREATED, servletRequest, servletResponse);
    }

    @PostMapping("/signin")
    public ResponseEntity<?> signin(
            @Valid @RequestBody SigninRequest request,
            HttpServletRequest servletRequest,
            HttpServletResponse servletResponse) {
        if (!students.existsByEmailIgnoreCase(normalizeEmail(request.email()))) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of("error", "Email or password is incorrect."));
        }
        return loginService.authenticate(normalizeEmail(request.email()), request.password(), request.remember(), "ROLE_STUDENT", HttpStatus.OK, servletRequest, servletResponse);
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<Map<String, String>> invalidForm(MethodArgumentNotValidException exception) {
        String error = exception.getBindingResult().getFieldErrors().stream()
                .findFirst()
                .map(FieldError::getDefaultMessage)
                .orElse("Check the submitted information.");
        return ResponseEntity.badRequest().body(Map.of("error", error));
    }

    private String normalizeEmail(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }

    public record SignupRequest(
            @NotBlank @Size(max = 100) String name,
            @NotBlank @Email @Size(max = 254) String email,
            @NotBlank @Size(min = 8, max = 72) String password,
            boolean remember) {
    }

    public record SigninRequest(
            @NotBlank @Email @Size(max = 254) String email,
            @NotBlank @Size(max = 72) String password,
            boolean remember) {
    }
}
