package com.Invitation.demo.services;

import com.Invitation.demo.entities.Order;
import com.Invitation.demo.entities.Template;
import com.Invitation.demo.entities.User;
import com.Invitation.demo.enums.OrderStatus;
import com.Invitation.demo.enums.TemplateStatus;
import com.Invitation.demo.repository.OrderRepository;
import com.Invitation.demo.repository.TemplateRepository;
import com.Invitation.demo.repository.UserRepository;
import com.Invitation.demo.requests.OrderRequest;
import com.Invitation.demo.responses.OrderResponse;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

@Service
@RequiredArgsConstructor
public class OrderService {

    private final OrderRepository orderRepository;
    private final UserRepository userRepository;
    private final TemplateRepository templateRepository;

    @Transactional(readOnly = true)
    public OrderResponse show(Long id) {
        return toResponse(findActive(id));
    }

    @Transactional(readOnly = true)
    public List<OrderResponse> findByUser(Long userId, OrderStatus status) {
        List<Order> orders = status == null
                ? orderRepository.findByUserIdAndDeletedAtIsNullOrderByCreatedAtDesc(userId)
                : orderRepository.findByUserIdAndStatusAndDeletedAtIsNullOrderByCreatedAtDesc(userId, status);
        return orders.stream().map(this::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public List<OrderResponse> deletedByUser(Long userId) {
        return orderRepository.findByUserIdAndDeletedAtIsNotNullOrderByCreatedAtDesc(userId)
                .stream().map(this::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public boolean hasPurchased(Long userId, Long templateId) {
        return orderRepository.existsByUserIdAndTemplateIdAndStatusAndDeletedAtIsNull(
                userId, templateId, OrderStatus.PAID);
    }

    @Transactional
    public OrderResponse store(OrderRequest request) {
        if (request.getUserId() == null) {
            throw new IllegalArgumentException("userId is required");
        }
        if (request.getTemplateId() == null) {
            throw new IllegalArgumentException("templateId is required");
        }

        User user = userRepository.findById(request.getUserId())
                .orElseThrow(() -> new EntityNotFoundException("User not found: " + request.getUserId()));
        Template template = templateRepository.findByIdAndDeletedAtIsNull(request.getTemplateId())
                .orElseThrow(() -> new EntityNotFoundException("Template not found: " + request.getTemplateId()));

        if (template.getStatus() != TemplateStatus.PUBLISHED || !template.isPremium()) {
            throw new IllegalArgumentException("This template is not for sale");
        }
        BigDecimal price = template.getPrice();
        if (price == null || price.signum() <= 0) {
            throw new IllegalArgumentException("This template has no price");
        }

        if (orderRepository.existsByUserIdAndTemplateIdAndStatusAndDeletedAtIsNull(
                user.getId(), template.getId(), OrderStatus.PAID)) {
            throw new IllegalStateException("You already bought this template");
        }
        if (orderRepository.existsByUserIdAndTemplateIdAndStatusAndDeletedAtIsNull(
                user.getId(), template.getId(), OrderStatus.PENDING)) {
            throw new IllegalStateException("You already have a pending order for this template");
        }

        Order order = Order.builder()
                .user(user)
                .template(template)
                .amount(price)               // always the server-side price
                .build();                    // currency, provider and PENDING status come from the defaults

        // TODO: create the Stripe Checkout session here and save its id with order.setProviderReference(...)

        return toResponse(orderRepository.save(order));
    }

    @Transactional
    public OrderResponse updateStatus(Long id, OrderRequest request) {
        Order order = findActive(id);
        OrderStatus next = request.getStatus();
        if (next == null) {
            throw new IllegalArgumentException("status is required");
        }

        OrderStatus current = order.getStatus();
        if (next != current && !isAllowedTransition(current, next)) {
            throw new IllegalStateException("Cannot change an order from " + current + " to " + next);
        }

        order.setStatus(next);
        if (request.getProviderReference() != null && !request.getProviderReference().isBlank()) {
            order.setProviderReference(request.getProviderReference().trim());
        }

        return toResponse(orderRepository.save(order));
    }

    @Transactional
    public void softDelete(Long id) {
        Order order = findActive(id);
        if (order.getStatus() == OrderStatus.PAID || order.getStatus() == OrderStatus.REFUNDED) {
            throw new IllegalStateException("Paid and refunded orders must be kept");
        }
        order.softDelete();
        orderRepository.save(order);
    }

    @Transactional
    public void permanentDelete(Long id) {
        Order order = orderRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Order not found: " + id));
        if (order.getDeletedAt() == null) {
            throw new IllegalStateException("Soft-delete the order first");
        }
        if (order.getStatus() == OrderStatus.PAID || order.getStatus() == OrderStatus.REFUNDED) {
            throw new IllegalStateException("Paid and refunded orders must be kept");
        }
        orderRepository.delete(order);
    }

    @Transactional
    public void restore(Long id) {
        Order order = orderRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Order not found: " + id));
        if (order.getDeletedAt() == null) {
            throw new IllegalStateException("Order is not deleted");
        }
        order.setDeletedAt(null);
        orderRepository.save(order);
    }

    // ---------- helpers ----------

    private Order findActive(Long id) {
        return orderRepository.findByIdAndDeletedAtIsNull(id)
                .orElseThrow(() -> new EntityNotFoundException("Order not found: " + id));
    }

    // PENDING -> PAID | FAILED, FAILED -> PENDING (retry), PAID -> REFUNDED
    private boolean isAllowedTransition(OrderStatus from, OrderStatus to) {
        return switch (from) {
            case PENDING -> to == OrderStatus.PAID || to == OrderStatus.FAILED;
            case FAILED -> to == OrderStatus.PENDING;
            case PAID -> to == OrderStatus.REFUNDED;
            case REFUNDED -> false;
        };
    }

    private OrderResponse toResponse(Order o) {
        Template t = o.getTemplate();

        return OrderResponse.builder()
                .id(o.getId())
                .userId(o.getUser().getId())
                .templateId(t != null ? t.getId() : null)
                .templateTitle(t != null ? t.getTitle() : null)
                .amount(o.getAmount())
                .currency(o.getCurrency())
                .provider(o.getProvider())
                .providerReference(o.getProviderReference())
                .status(o.getStatus())
                .createdAt(o.getCreatedAt())
                .deletedAt(o.getDeletedAt())
                .build();
    }
}