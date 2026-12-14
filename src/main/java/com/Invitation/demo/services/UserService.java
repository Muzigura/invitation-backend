package com.Invitation.demo.services;

import com.Invitation.demo.entities.User;
import com.Invitation.demo.enums.Role;
import com.Invitation.demo.repository.AssetRepository;
import com.Invitation.demo.repository.ContactRepository;
import com.Invitation.demo.repository.EventRepository;
import com.Invitation.demo.repository.OrderRepository;
import com.Invitation.demo.repository.UserRepository;
import com.Invitation.demo.requests.UserRequest;
import com.Invitation.demo.responses.UserResponse;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;

@Service
@RequiredArgsConstructor
public class UserService {

    private static final int MIN_PASSWORD_LENGTH = 8;
    private static final int MAX_PASSWORD_LENGTH = 72;     // BCrypt ignores everything after 72 bytes
    private static final int MAX_NAME_LENGTH = 100;
    private static final Pattern EMAIL = Pattern.compile("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$");

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final EventRepository eventRepository;
    private final OrderRepository orderRepository;
    private final AssetRepository assetRepository;
    private final ContactRepository contactRepository;

    @Transactional(readOnly = true)
    public UserResponse show(Long id) {
        return toResponse(findActive(id));
    }

    @Transactional(readOnly = true)
    public List<UserResponse> index(Role role) {
        List<User> users = role == null
                ? userRepository.findByDeletedAtIsNullOrderByNameAsc()
                : userRepository.findByRoleAndDeletedAtIsNullOrderByNameAsc(role);
        return users.stream().map(this::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public List<UserResponse> deleted() {
        return userRepository.findByDeletedAtIsNotNullOrderByNameAsc()
                .stream().map(this::toResponse).toList();
    }

    @Transactional
    public UserResponse store(UserRequest request) {
        String email = normalizeEmail(request.getEmail());
        String name = cleanName(request.getName());
        validatePassword(request.getPassword());

        // the DB unique key on email also covers soft-deleted accounts
        if (userRepository.existsByEmail(email)) {
            throw new IllegalArgumentException("An account with this email already exists");
        }

        User user = User.builder()
                .email(email)
                .name(name)
                .passwordHash(passwordEncoder.encode(request.getPassword()))
                .build();                                   // role defaults to USER

        return toResponse(userRepository.save(user));
    }

    @Transactional
    public UserResponse update(Long id, UserRequest request) {
        User user = findActive(id);

        // null = unchanged, blank = clear the name
        if (request.getName() != null) user.setName(cleanName(request.getName()));

        if (request.getEmail() != null) {
            String email = normalizeEmail(request.getEmail());
            if (userRepository.existsByEmailAndIdNot(email, id)) {
                throw new IllegalArgumentException("An account with this email already exists");
            }
            user.setEmail(email);
        }

        return toResponse(userRepository.save(user));
    }

    @Transactional
    public void changePassword(Long id, UserRequest request) {
        User user = findActive(id);

        if (request.getCurrentPassword() == null
                || !passwordEncoder.matches(request.getCurrentPassword(), user.getPasswordHash())) {
            throw new IllegalArgumentException("Current password is incorrect");
        }
        validatePassword(request.getNewPassword());
        if (passwordEncoder.matches(request.getNewPassword(), user.getPasswordHash())) {
            throw new IllegalArgumentException("The new password must be different from the current one");
        }

        user.setPasswordHash(passwordEncoder.encode(request.getNewPassword()));
        userRepository.save(user);

        // TODO: invalidate this user's other sessions / refresh tokens once login exists
    }

    @Transactional
    public UserResponse updateRole(Long id, UserRequest request) {
        if (request.getRole() == null) {
            throw new IllegalArgumentException("role is required (USER or ADMIN)");
        }
        User user = findActive(id);

        if (user.getRole() == Role.ADMIN && request.getRole() != Role.ADMIN) {
            assertNotLastAdmin();
        }
        user.setRole(request.getRole());

        return toResponse(userRepository.save(user));
    }

    @Transactional
    public void softDelete(Long id) {
        User user = findActive(id);
        if (user.getRole() == Role.ADMIN) {
            assertNotLastAdmin();
        }
        user.softDelete();
        userRepository.save(user);

        // TODO: revoke this user's sessions / refresh tokens once login exists
    }

    @Transactional
    public void permanentDelete(Long id) {
        User user = userRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("User not found: " + id));
        if (user.getDeletedAt() == null) {
            throw new IllegalStateException("Soft-delete the user first");
        }
        if (orderRepository.existsByUserId(id)) {
            throw new IllegalStateException("User has orders and must be kept for the payment history");
        }
        if (eventRepository.existsByHostId(id)) {
            throw new IllegalStateException("User still has events");
        }
        if (assetRepository.existsByOwnerId(id)) {
            throw new IllegalStateException("User still has uploaded assets");
        }
        if (contactRepository.existsByOwnerId(id)) {
            throw new IllegalStateException("User still has contacts");
        }
        userRepository.delete(user);
    }

    @Transactional
    public void restore(Long id) {
        User user = userRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("User not found: " + id));
        if (user.getDeletedAt() == null) {
            throw new IllegalStateException("User is not deleted");
        }
        user.setDeletedAt(null);
        userRepository.save(user);
    }

    // ---------- helpers ----------

    private User findActive(Long id) {
        return userRepository.findByIdAndDeletedAtIsNull(id)
                .orElseThrow(() -> new EntityNotFoundException("User not found: " + id));
    }

    private void assertNotLastAdmin() {
        if (userRepository.countByRoleAndDeletedAtIsNull(Role.ADMIN) <= 1) {
            throw new IllegalStateException("There must be at least one active admin");
        }
    }

    private String normalizeEmail(String email) {
        if (email == null || email.isBlank()) {
            throw new IllegalArgumentException("Email is required");
        }
        String e = email.trim().toLowerCase(Locale.ROOT);
        if (!EMAIL.matcher(e).matches()) {
            throw new IllegalArgumentException("Invalid email address: " + email);
        }
        return e;
    }

    // trims; blank becomes null
    private String cleanName(String name) {
        if (name == null || name.isBlank()) return null;
        String trimmed = name.trim();
        if (trimmed.length() > MAX_NAME_LENGTH) {
            throw new IllegalArgumentException("Name is too long (max " + MAX_NAME_LENGTH + " characters)");
        }
        return trimmed;
    }

    private void validatePassword(String password) {
        if (password == null || password.length() < MIN_PASSWORD_LENGTH) {
            throw new IllegalArgumentException("Password must be at least " + MIN_PASSWORD_LENGTH + " characters");
        }
        if (password.getBytes(java.nio.charset.StandardCharsets.UTF_8).length > MAX_PASSWORD_LENGTH) {
            throw new IllegalArgumentException("Password is too long (max " + MAX_PASSWORD_LENGTH + " bytes)");
        }
        boolean hasLetter = password.chars().anyMatch(Character::isLetter);
        boolean hasDigit = password.chars().anyMatch(Character::isDigit);
        if (!hasLetter || !hasDigit) {
            throw new IllegalArgumentException("Password must contain at least one letter and one digit");
        }
    }

    // never copy passwordHash into a response
    private UserResponse toResponse(User u) {
        return UserResponse.builder()
                .id(u.getId())
                .email(u.getEmail())
                .name(u.getName())
                .role(u.getRole())
                .createdAt(u.getCreatedAt())
                .deletedAt(u.getDeletedAt())
                .build();
    }
}