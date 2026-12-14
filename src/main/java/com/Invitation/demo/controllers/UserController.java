package com.Invitation.demo.controllers;

import com.Invitation.demo.enums.Role;
import com.Invitation.demo.requests.UserRequest;
import com.Invitation.demo.responses.UserResponse;
import com.Invitation.demo.services.UserService;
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
public class UserController {

    private final UserService userService;

    // Get a single User record
    @QueryMapping
    public UserResponse getUser(@Argument Long userId) {
        return userService.show(userId);
    }

    // Get all User records (admin only, optionally filtered by role)
    @QueryMapping
    public List<UserResponse> getUsers(@Argument Role role) {
        return userService.index(role);
    }

    // Get all soft-deleted User records (admin only, for restore)
    @QueryMapping
    public List<UserResponse> getDeletedUsers() {
        return userService.deleted();
    }

    // Add a User record (registration: always created with the USER role)
    @MutationMapping
    public HttpResponse addUser(
            @Argument String name,
            @Argument String email,
            @Argument String password) {
        try {
            userService.store(new UserRequest(
                    name, email, password, null, null, null
            ));
            return new HttpResponse(true, "User created successfully", HttpStatus.CREATED);
        } catch (EntityNotFoundException | IllegalArgumentException e) {
            return new HttpResponse(false, "Failed to create User: " + e.getMessage(), HttpStatus.BAD_REQUEST);
        } catch (Exception e) {
            return new HttpResponse(false, "An error occurred: " + e.getMessage(), HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    // Update a User record (null arguments are left unchanged; blank name clears it)
    @MutationMapping
    public HttpResponse updateUser(
            @Argument Long userId,
            @Argument String name,
            @Argument String email) {
        try {
            userService.update(userId, new UserRequest(
                    name, email, null, null, null, null
            ));
            return new HttpResponse(true, "User updated successfully", HttpStatus.OK);
        } catch (EntityNotFoundException | IllegalArgumentException e) {
            return new HttpResponse(false, "Failed to update User: " + e.getMessage(), HttpStatus.BAD_REQUEST);
        } catch (Exception e) {
            return new HttpResponse(false, "An error occurred: " + e.getMessage(), HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    // Change a User's password (the current password must be correct)
    @MutationMapping
    public HttpResponse changePassword(
            @Argument Long userId,
            @Argument String currentPassword,
            @Argument String newPassword) {
        try {
            userService.changePassword(userId, new UserRequest(
                    null, null, null, currentPassword, newPassword, null
            ));
            return new HttpResponse(true, "Password changed successfully", HttpStatus.OK);
        } catch (EntityNotFoundException | IllegalArgumentException e) {
            return new HttpResponse(false, "Failed to change password: " + e.getMessage(), HttpStatus.BAD_REQUEST);
        } catch (Exception e) {
            return new HttpResponse(false, "An error occurred: " + e.getMessage(), HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    // Change a User's role (admin only)
    @MutationMapping
    public HttpResponse updateUserRole(
            @Argument Long userId,
            @Argument Role role) {
        try {
            userService.updateRole(userId, new UserRequest(
                    null, null, null, null, null, role
            ));
            return new HttpResponse(true, "User role updated successfully", HttpStatus.OK);
        } catch (EntityNotFoundException | IllegalArgumentException e) {
            return new HttpResponse(false, "Failed to update User role: " + e.getMessage(), HttpStatus.BAD_REQUEST);
        } catch (IllegalStateException e) {
            return new HttpResponse(false, "Failed to update User role: " + e.getMessage(), HttpStatus.CONFLICT);
        } catch (Exception e) {
            return new HttpResponse(false, "An error occurred: " + e.getMessage(), HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    // Soft-delete a User (the account is disabled; events and orders stay)
    @MutationMapping
    public HttpResponse deleteUser(@Argument Long userId) {
        try {
            userService.softDelete(userId);
            return new HttpResponse(true, "User soft-deleted successfully", HttpStatus.OK);
        } catch (EntityNotFoundException e) {
            return new HttpResponse(false, "User not found: " + e.getMessage(), HttpStatus.NOT_FOUND);
        } catch (IllegalStateException e) {
            return new HttpResponse(false, "Failed to delete User: " + e.getMessage(), HttpStatus.CONFLICT);
        } catch (Exception e) {
            return new HttpResponse(false, "An error occurred: " + e.getMessage(), HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    // Permanently delete a User record (must be soft-deleted first; only if nothing else references it)
    @MutationMapping
    public HttpResponse permanentDeleteUser(@Argument Long userId) {
        try {
            userService.permanentDelete(userId);
            return new HttpResponse(true, "User deleted successfully", HttpStatus.OK);
        } catch (EntityNotFoundException e) {
            return new HttpResponse(false, "Failed to delete User: " + e.getMessage(), HttpStatus.BAD_REQUEST);
        } catch (IllegalStateException e) {
            return new HttpResponse(false, "Failed to delete User: " + e.getMessage(), HttpStatus.CONFLICT);
        } catch (Exception e) {
            return new HttpResponse(false, "An error occurred: " + e.getMessage(), HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    // Restore a deleted User
    @MutationMapping
    public HttpResponse restoreUser(@Argument Long userId) {
        try {
            userService.restore(userId);
            return new HttpResponse(true, "User restored successfully", HttpStatus.OK);
        } catch (EntityNotFoundException e) {
            return new HttpResponse(false, "User not found: " + e.getMessage(), HttpStatus.NOT_FOUND);
        } catch (IllegalStateException e) {
            return new HttpResponse(false, "Failed to restore User: " + e.getMessage(), HttpStatus.CONFLICT);
        } catch (Exception e) {
            return new HttpResponse(false, "An error occurred: " + e.getMessage(), HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }
}