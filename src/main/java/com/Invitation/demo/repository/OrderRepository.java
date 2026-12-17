package com.Invitation.demo.repository;

import com.Invitation.demo.entities.Order;
import com.Invitation.demo.enums.OrderStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface OrderRepository extends JpaRepository<Order, Long> {
    Optional<Order> findByIdAndDeletedAtIsNull(Long id);
    List<Order> findByUserIdAndDeletedAtIsNullOrderByCreatedAtDesc(Long userId);
    List<Order> findByUserIdAndStatusAndDeletedAtIsNullOrderByCreatedAtDesc(Long userId, OrderStatus status);
    List<Order> findByUserIdAndDeletedAtIsNotNullOrderByCreatedAtDesc(Long userId);
    boolean existsByUserIdAndTemplateIdAndStatusAndDeletedAtIsNull(Long userId, Long templateId, OrderStatus status);
    boolean existsByTemplateId(Long templateId);
    boolean existsByUserId(Long userId);
}