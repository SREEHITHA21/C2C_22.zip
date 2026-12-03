package com.university.timetable.controller;

import com.university.timetable.config.JwtService;
import com.university.timetable.dto.AuthDtos.*;
import com.university.timetable.entity.*;
import com.university.timetable.repository.*;
import jakarta.validation.Valid;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api")
public class AuthController {

    private final UserRepository userRepo;
    private final DepartmentRepository deptRepo;
    private final FacultyRepository facultyRepo;
    private final StudentRepository studentRepo;
    private final PasswordEncoder encoder;
    private final JwtService jwtService;

    public AuthController(
            UserRepository userRepo,
            DepartmentRepository deptRepo,
            FacultyRepository facultyRepo,
            StudentRepository studentRepo,
            PasswordEncoder encoder,
            JwtService jwtService) {
        this.userRepo = userRepo;
        this.deptRepo = deptRepo;
        this.facultyRepo = facultyRepo;
        this.studentRepo = studentRepo;
        this.encoder = encoder;
        this.jwtService = jwtService;
    }

    @GetMapping("/health")
    public Map<String, String> health() {
        return Map.of("status", "UP", "service", "Spring Boot Timetable Backend");
    }

    @PostMapping("/auth/login")
    public ResponseEntity<AuthResponse> login(@Valid @RequestBody LoginRequest req) {
        User user = userRepo.findByUsername(req.username())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid username or password"));

        if (!encoder.matches(req.password(), user.getPasswordHash())) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid username or password");
        }

        Long profileId = resolveProfileId(user);
        String token = jwtService.generateToken(user.getUsername(), user.getRole().name(), user.getId());
        return ResponseEntity.ok(new AuthResponse(
                token, user.getId(), user.getUsername(), user.getFullName(), user.getEmail(), user.getRole().name(), profileId));
    }

    @PostMapping("/auth/register")
    public ResponseEntity<AuthResponse> register(@Valid @RequestBody RegisterRequest req) {
        if (userRepo.existsByUsername(req.username()) || userRepo.existsByEmail(req.email())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Username or email already exists");
        }
        Role role;
        try {
            role = Role.valueOf(req.role().toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid role: " + req.role());
        }

        User user = new User();
        user.setUsername(req.username());
        user.setEmail(req.email());
        user.setPasswordHash(encoder.encode(req.password()));
        user.setFullName(req.fullName());
        user.setRole(role);
        user.setActive(true);
        user = userRepo.save(user);

        Department dept = req.departmentId() != null
                ? deptRepo.findById(req.departmentId()).orElseGet(() -> deptRepo.findAll().stream().findFirst().orElse(null))
                : deptRepo.findAll().stream().findFirst().orElse(null);

        if (role == Role.FACULTY && dept != null) {
            Faculty f = new Faculty();
            f.setUser(user);
            f.setDepartment(dept);
            f.setEmployeeCode(req.codeOrRoll() != null && !req.codeOrRoll().isBlank() ? req.codeOrRoll() : "FAC-" + user.getId());
            f.setDesignation(req.designation() != null && !req.designation().isBlank() ? req.designation() : "Assistant Professor");
            f.setMaxWeeklyHours(14);
            facultyRepo.save(f);
        } else if (role == Role.STUDENT && dept != null) {
            Student s = new Student();
            s.setUser(user);
            s.setDepartment(dept);
            s.setRollNumber(req.codeOrRoll() != null && !req.codeOrRoll().isBlank() ? req.codeOrRoll() : "STU-" + user.getId());
            s.setSemester(req.semester() != null ? req.semester() : 5);
            s.setBatchYear(2024);
            s.setCompletedCourseCodes("CS101,MA101");
            studentRepo.save(s);
        }

        Long profileId = resolveProfileId(user);
        String token = jwtService.generateToken(user.getUsername(), user.getRole().name(), user.getId());
        return ResponseEntity.status(HttpStatus.CREATED).body(new AuthResponse(
                token, user.getId(), user.getUsername(), user.getFullName(), user.getEmail(), user.getRole().name(), profileId));
    }

    private Long resolveProfileId(User user) {
        if (user.getRole() == Role.FACULTY) {
            return facultyRepo.findByUserId(user.getId()).map(Faculty::getId).orElse(null);
        }
        if (user.getRole() == Role.STUDENT) {
            return studentRepo.findByUserId(user.getId()).map(Student::getId).orElse(null);
        }
        return user.getId();
    }
}
