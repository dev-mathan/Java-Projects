
package com.mathan.nimbusvault.repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import com.mathan.nimbusvault.entity.PublicFileShare;

public interface PublicFileShareRepository
        extends JpaRepository<PublicFileShare, UUID> {

    Optional<PublicFileShare> findByShareToken(String shareToken);

    boolean existsByShareToken(String shareToken);

    List<PublicFileShare> findByOwner_Id(UUID ownerId);

    Optional<PublicFileShare> findByIdAndOwner_Id(
            UUID id, UUID ownerId);

    // Delete all public links associated with a file
    void deleteByFile_Id(UUID fileId);
}
