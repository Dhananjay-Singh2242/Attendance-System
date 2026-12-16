package com.ampliedtech.attendance.service.impl;

import com.ampliedtech.attendance.service.UserService;

import static net.logstash.logback.argument.StructuredArguments.kv;

import com.ampliedtech.attendance.document.AttendanceDocument;
import com.ampliedtech.attendance.entity.User;
import com.ampliedtech.attendance.exception.KeycloakIntegrationException;
import com.ampliedtech.attendance.exception.UnauthorizedException;
import com.ampliedtech.attendance.exception.UserNotFoundException;
import com.ampliedtech.attendance.repository.jpa.UserRepository;
import com.ampliedtech.attendance.mapper.AttendanceMapper;
import com.ampliedtech.attendance.mapper.UserMapper;
import com.ampliedtech.attendance.mapper.UserMapper;
import com.ampliedtech.attendance.repository.mongo.AttendanceRepository;
import com.ampliedtech.attendance.dto.request.UpdateUserRequest;
import com.ampliedtech.attendance.dto.response.AttendanceSummaryResponse;
import com.ampliedtech.attendance.dto.response.AttendanceResponse;
import com.ampliedtech.attendance.dto.response.DeleteUserResponse;
import com.ampliedtech.attendance.dto.response.UpdateUserResponse;
import com.ampliedtech.attendance.dto.response.UserResponse;
import com.ampliedtech.attendance.enums.Role;
import com.ampliedtech.attendance.util.KeycloakRoleUtil;
import org.springframework.security.core.Authentication;
import org.springframework.context.annotation.Lazy;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;
import org.springframework.beans.factory.annotation.Value;
import org.keycloak.admin.client.Keycloak;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@Service
public class UserServiceImpl implements UserService {

    private static final Logger log = LoggerFactory.getLogger(UserServiceImpl.class);
    private final UserRepository userRepository;
    private final AttendanceRepository attendanceRepository;
    private final KeycloakRoleUtil roleUtil;
    private final Keycloak keycloak;
    private final String keycloakRealm;

    public UserServiceImpl(@Lazy UserRepository userRepository,
            AttendanceRepository attendanceRepository, KeycloakRoleUtil roleUtil,
            Keycloak keycloak,
            @Value("${keycloak.realm:keycloak-demo}") String keycloakRealm) {
        this.userRepository = userRepository;
        this.attendanceRepository = attendanceRepository;
        this.roleUtil = roleUtil;
        this.keycloak = keycloak;
        this.keycloakRealm = keycloakRealm;
    }

    @Override
    public User findOrCreateUserByJwt(Jwt jwt) {
        String keycloakId = jwt.getSubject();
        String email = jwt.getClaimAsString("email");
        String name = jwt.getClaimAsString("name");
        List<String> roles = roleUtil.extractRoles(jwt);
        Role role = roles.stream().anyMatch(r -> "ADMIN".equalsIgnoreCase(r)) ? Role.ROLE_ADMIN : Role.ROLE_USER;

        return userRepository.findByKeycloakId(keycloakId)
                .orElseGet(() -> {
                    User newUser = new User();
                    newUser.setKeycloakId(keycloakId);
                    newUser.setEmail(email);
                    newUser.setName(name);
                    newUser.setRole(role);
                    User saved = userRepository.save(newUser);
                    log.info("Local user provisioned from token {} {}", kv("localUserId", saved.getId()), kv("role", role));
                    return saved;
                });
    }

    @Override
    public UserDetails loadUserByUsername(String email) throws UsernameNotFoundException {
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new UsernameNotFoundException("User not found with email: " + email));

        return org.springframework.security.core.userdetails.User.builder()
                .username(user.getEmail())
                .build();
    }
    

    @Override
    public DeleteUserResponse deleteUser(Long id) {
        User user = userRepository.findById(id)
                .orElseThrow(() -> new UserNotFoundException(id));
        try {
            keycloak.realm(keycloakRealm)
                    .users()
                    .get(user.getKeycloakId())
                    .remove();
        } catch (Exception e) {
            throw new KeycloakIntegrationException("Failed to delete user from Keycloak", e);
        }
        userRepository.delete(user);
        log.info("Admin deleted user {} {}", kv("targetUserId", id), kv("targetKeycloakId", user.getKeycloakId()));
        return new DeleteUserResponse(id, 
            "User deleted from keycloak and db", 
        LocalDateTime.now());
    }

    @Override
    public UpdateUserResponse updateUser(Long id, UpdateUserRequest updateData) {
        User user = userRepository.findById(id)
                .orElseThrow(() -> new UserNotFoundException(id));
        if (updateData.getName() != null && !updateData.getName().isEmpty()) {
            user.setName(updateData.getName());
        }
        User savedUser = userRepository.save(user);
        log.info("Admin updated user {}", kv("targetUserId", id));
        return UserMapper.toUpdateResponse(savedUser);
    }

    @Override
    public Page<UserResponse> getAllUsers(int page, int size) {
        Pageable pageable = PageRequest.of(page, size, Sort.by("id").descending());
        Page<User> userPage = userRepository.findAll(pageable);
        return userPage.map(UserMapper::toResponse);
    }

    @Override
    public Page<AttendanceResponse> getAllAttendance(int page, int size) {
        Pageable pageable = PageRequest.of(page, size, Sort.by("id").ascending());
        Page<AttendanceDocument> attendancePage = attendanceRepository.findAll(pageable);
        return attendancePage.map(AttendanceMapper::toResponse);
    }

    @Override
    public List<AttendanceSummaryResponse> getCurrentUserAttendance() {

        // With a JWT the authentication name is the Keycloak user id, not the email
        String keycloakId = SecurityContextHolder.getContext().getAuthentication().getName();

        List<AttendanceDocument> attendanceList = attendanceRepository.findAllByKeycloakIdOrderByDateDesc(keycloakId);

        if (attendanceList.isEmpty()) {
            return List.of();
        }
        return attendanceList.stream()
                .map(AttendanceMapper::toSummaryResponse)
                .toList();
    }
    @Override
    public void ensureUserExists(Jwt jwt) {
        findOrCreateUserByJwt(jwt);
    }

    @Override
    public UserResponse getCurrentUser() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (!(auth.getPrincipal() instanceof Jwt jwt)) {
            throw new UnauthorizedException("Invalid authentication");
        }
        User user = findOrCreateUserByJwt(jwt);
    return new UserResponse(
            user.getId(),
            user.getKeycloakId(),
            user.getEmail(),
            user.getName(),
            roleUtil.extractRoles(jwt)
    );
    }

    @Override
    public List<UserResponse> searchUsers(String keyword) {
        keyword = keyword.trim();
        return userRepository
                .findByEmailContainingIgnoreCaseOrNameContainingIgnoreCase(keyword, keyword)
                .stream()
                .map(UserMapper::toResponse)
                .toList();
    }

    @Override
    public List<AttendanceResponse> getAttendanceByDate(LocalDate date) {
        return attendanceRepository.findByDate(date).stream()
                .map(AttendanceMapper::toResponse)
                .toList();
    }
}