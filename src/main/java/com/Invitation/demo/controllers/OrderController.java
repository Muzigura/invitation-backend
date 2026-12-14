package com.Invitation.demo.controllers;

import com.Invitation.demo.enums.OrderStatus;
import com.Invitation.demo.requests.OrderRequest;
import com.Invitation.demo.responses.OrderResponse;
import com.Invitation.demo.services.OrderService;
import com.Invitation.demo.utils.HttpResponse;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.graphql.data.method.annotation.Argument;
import org.springframework.graphql.data.method.annotation.MutationMapping;
import org.springframework.graphql.data.method.annotation.QueryMapping;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;

import java.util.List;

@Controller
@RequiredArgsConstructor
public class OrderController {

    private final OrderService orderService;

    // Get a single Order record
    @QueryMapping
    public OrderResponse getOrder(@Argument Long orderId) {
        return orderService.show(orderId);
    }

    // Get all Order records of a user (optionally filtered by status)
    @QueryMapping
    public List<OrderResponse> getOrdersByUser(@Argument Long userId, @Argument OrderStatus status) {
        return orderService.findByUser(userId, status);
    }

    // Get all soft-deleted Order records of a user (for restore)
    @QueryMapping
    public List<OrderResponse> getDeletedOrdersByUser(@Argument Long userId) {
        return orderService.deletedByUser(userId);
    }

    // Has the user paid for this premium template?
    @QueryMapping
    public boolean hasPurchasedTemplate(@Argument Long userId, @Argument Long templateId) {
        return orderService.hasPurchased(userId, templateId);
    }

    // Add an Order record (PENDING; the price is read from the template, never from the client)
    @MutationMapping
    public HttpResponse addOrder(
            @Argument Long userId,
            @Argument Long templateId) {
        try {
            orderService.store(new OrderRequest(
                    userId, templateId, null, null
            ));
            return new HttpResponse(true, "Order created successfully", HttpStatus.CREATED);
        } catch (EntityNotFoundException | IllegalArgumentException e) {
            return new HttpResponse(false, "Failed to create Order: " + e.getMessage(), HttpStatus.BAD_REQUEST);
        } catch (IllegalStateException e) {
            return new HttpResponse(false, "Failed to create Order: " + e.getMessage(), HttpStatus.CONFLICT);
        } catch (Exception e) {
            return new HttpResponse(false, "An error occurred: " + e.getMessage(), HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    // Update the status of an Order (ADMIN / payment webhook only, see notes)
    @MutationMapping
    public HttpResponse updateOrderStatus(
            @Argument Long orderId,
            @Argument OrderStatus status,
            @Argument String providerReference) {
        try {
            orderService.updateStatus(orderId, new OrderRequest(
                    null, null, status, providerReference
            ));
            return new HttpResponse(true, "Order updated successfully", HttpStatus.OK);
        } catch (EntityNotFoundException | IllegalArgumentException e) {
            return new HttpResponse(false, "Failed to update Order: " + e.getMessage(), HttpStatus.BAD_REQUEST);
        } catch (IllegalStateException e) {
            return new HttpResponse(false, "Failed to update Order: " + e.getMessage(), HttpStatus.CONFLICT);
        } catch (Exception e) {
            return new HttpResponse(false, "An error occurred: " + e.getMessage(), HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    // Soft-delete an Order (only PENDING or FAILED orders)
    @MutationMapping
    public HttpResponse deleteOrder(@Argument Long orderId) {
        try {
            orderService.softDelete(orderId);
            return new HttpResponse(true, "Order soft-deleted successfully", HttpStatus.OK);
        } catch (EntityNotFoundException e) {
            return new HttpResponse(false, "Order not found: " + e.getMessage(), HttpStatus.NOT_FOUND);
        } catch (IllegalStateException e) {
            return new HttpResponse(false, "Failed to delete Order: " + e.getMessage(), HttpStatus.CONFLICT);
        } catch (Exception e) {
            return new HttpResponse(false, "An error occurred: " + e.getMessage(), HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    // Permanently delete an Order record (must be soft-deleted first; never PAID or REFUNDED)
    @MutationMapping
    public HttpResponse permanentDeleteOrder(@Argument Long orderId) {
        try {
            orderService.permanentDelete(orderId);
            return new HttpResponse(true, "Order deleted successfully", HttpStatus.OK);
        } catch (EntityNotFoundException e) {
            return new HttpResponse(false, "Failed to delete Order: " + e.getMessage(), HttpStatus.BAD_REQUEST);
        } catch (IllegalStateException e) {
            return new HttpResponse(false, "Failed to delete Order: " + e.getMessage(), HttpStatus.CONFLICT);
        } catch (Exception e) {
            return new HttpResponse(false, "An error occurred: " + e.getMessage(), HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    // Restore a deleted Order
    @MutationMapping
    public HttpResponse restoreOrder(@Argument Long orderId) {
        try {
            orderService.restore(orderId);
            return new HttpResponse(true, "Order restored successfully", HttpStatus.OK);
        } catch (EntityNotFoundException e) {
            return new HttpResponse(false, "Order not found: " + e.getMessage(), HttpStatus.NOT_FOUND);
        } catch (IllegalStateException e) {
            return new HttpResponse(false, "Failed to restore Order: " + e.getMessage(), HttpStatus.CONFLICT);
        } catch (Exception e) {
            return new HttpResponse(false, "An error occurred: " + e.getMessage(), HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }
}