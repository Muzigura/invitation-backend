package com.Invitation.demo.repository;

import com.Invitation.demo.entities.User;
import com.Invitation.demo.enums.Role;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Long> {

    Optional<User> findByIdAndDeletedAtIsNull(Long id);

    Optional<User> findByEmail(String email);

    List<User> findByDeletedAtIsNullOrderByNameAsc();

    List<User> findByRoleAndDeletedAtIsNullOrderByNameAsc(Role role);

    List<User> findByDeletedAtIsNotNullOrderByNameAsc();

    boolean existsByEmail(String email);

    boolean existsByEmailAndIdNot(String email, Long id);

    long countByRoleAndDeletedAtIsNull(Role role);
}