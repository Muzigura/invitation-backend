package com.Invitation.demo.repository;

import com.Invitation.demo.entities.Contact;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface ContactRepository extends JpaRepository<Contact, Long> {

    Optional<Contact> findByIdAndDeletedAtIsNull(Long id);

    List<Contact> findByOwnerIdAndDeletedAtIsNullOrderByNameAsc(Long ownerId);

    List<Contact> findByOwnerIdAndGroupNameIgnoreCaseAndDeletedAtIsNullOrderByNameAsc(Long ownerId, String groupName);

    List<Contact> findByOwnerIdAndDeletedAtIsNotNullOrderByNameAsc(Long ownerId);

    boolean existsByOwnerIdAndEmail(Long ownerId, String email);

    boolean existsByOwnerIdAndEmailAndIdNot(Long ownerId, String email, Long id);

    @Query("select distinct c.groupName from Contact c " +
            "where c.owner.id = :ownerId and c.deletedAt is null and c.groupName is not null " +
            "order by c.groupName")
    List<String> findDistinctGroupNames(@Param("ownerId") Long ownerId);

    boolean existsByOwnerId(Long ownerId);
}