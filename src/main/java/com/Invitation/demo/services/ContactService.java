package com.Invitation.demo.services;

import com.Invitation.demo.entities.Contact;
import com.Invitation.demo.entities.User;
import com.Invitation.demo.repository.ContactRepository;
import com.Invitation.demo.repository.UserRepository;
import com.Invitation.demo.requests.ContactRequest;
import com.Invitation.demo.responses.ContactResponse;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;

@Service
@RequiredArgsConstructor
public class ContactService {

    private static final Pattern EMAIL =
            Pattern.compile("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$");

    private final ContactRepository contactRepository;
    private final UserRepository userRepository;

    @Transactional(readOnly = true)
    public ContactResponse show(Long id) {
        return toResponse(findActive(id));
    }

    @Transactional(readOnly = true)
    public List<ContactResponse> findByOwner(Long ownerId, String groupName) {
        List<Contact> contacts = isBlank(groupName)
                ? contactRepository.findByOwnerIdAndDeletedAtIsNullOrderByNameAsc(ownerId)
                : contactRepository.findByOwnerIdAndGroupNameIgnoreCaseAndDeletedAtIsNullOrderByNameAsc(
                ownerId, groupName.trim());
        return contacts.stream().map(this::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public List<String> groups(Long ownerId) {
        return contactRepository.findDistinctGroupNames(ownerId);
    }

    @Transactional(readOnly = true)
    public List<ContactResponse> deletedByOwner(Long ownerId) {
        return contactRepository.findByOwnerIdAndDeletedAtIsNotNullOrderByNameAsc(ownerId)
                .stream().map(this::toResponse).toList();
    }

    @Transactional
    public ContactResponse store(ContactRequest request) {
        if (request.getOwnerId() == null) {
            throw new IllegalArgumentException("ownerId is required");
        }
        if (isBlank(request.getName())) {
            throw new IllegalArgumentException("Contact name is required");
        }
        String email = normalizeEmail(request.getEmail());

        User owner = userRepository.findById(request.getOwnerId())
                .orElseThrow(() -> new EntityNotFoundException("User not found: " + request.getOwnerId()));

        // the DB unique key (owner_id, email) also covers soft-deleted rows
        if (contactRepository.existsByOwnerIdAndEmail(owner.getId(), email)) {
            throw new IllegalArgumentException(
                    "A contact with this email already exists (it may be in the deleted list; restore it instead)");
        }

        Contact contact = Contact.builder()
                .owner(owner)
                .name(request.getName().trim())
                .email(email)
                .groupName(isBlank(request.getGroupName()) ? null : request.getGroupName().trim())
                .build();

        return toResponse(contactRepository.save(contact));
    }

    @Transactional
    public ContactResponse update(Long id, ContactRequest request) {
        Contact contact = findActive(id);

        if (request.getName() != null) {
            if (request.getName().isBlank()) {
                throw new IllegalArgumentException("Contact name cannot be empty");
            }
            contact.setName(request.getName().trim());
        }
        if (request.getEmail() != null) {
            String email = normalizeEmail(request.getEmail());
            if (contactRepository.existsByOwnerIdAndEmailAndIdNot(contact.getOwner().getId(), email, id)) {
                throw new IllegalArgumentException("A contact with this email already exists");
            }
            contact.setEmail(email);
        }
        if (request.getGroupName() != null) {
            // blank string clears the group
            contact.setGroupName(request.getGroupName().isBlank() ? null : request.getGroupName().trim());
        }

        return toResponse(contactRepository.save(contact));
    }

    @Transactional
    public void softDelete(Long id) {
        Contact contact = findActive(id);
        contact.softDelete();
        contactRepository.save(contact);
    }

    @Transactional
    public void permanentDelete(Long id) {
        Contact contact = contactRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Contact not found: " + id));
        contactRepository.delete(contact);
    }

    @Transactional
    public void restore(Long id) {
        Contact contact = contactRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Contact not found: " + id));
        if (contact.getDeletedAt() == null) {
            throw new IllegalStateException("Contact is not deleted");
        }
        contact.setDeletedAt(null);
        contactRepository.save(contact);
    }

    // ---------- helpers ----------

    private Contact findActive(Long id) {
        return contactRepository.findByIdAndDeletedAtIsNull(id)
                .orElseThrow(() -> new EntityNotFoundException("Contact not found: " + id));
    }

    private String normalizeEmail(String email) {
        if (isBlank(email)) {
            throw new IllegalArgumentException("Contact email is required");
        }
        String e = email.trim().toLowerCase(Locale.ROOT);
        if (!EMAIL.matcher(e).matches()) {
            throw new IllegalArgumentException("Invalid email address: " + email);
        }
        return e;
    }

    private boolean isBlank(String s) {
        return s == null || s.isBlank();
    }

    private ContactResponse toResponse(Contact c) {
        return ContactResponse.builder()
                .id(c.getId())
                .ownerId(c.getOwner().getId())
                .name(c.getName())
                .email(c.getEmail())
                .groupName(c.getGroupName())
                .createdAt(c.getCreatedAt())
                .deletedAt(c.getDeletedAt())
                .build();
    }
}