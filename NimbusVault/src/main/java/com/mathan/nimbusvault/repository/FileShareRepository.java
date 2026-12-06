
package com.mathan.nimbusvault.repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import com.mathan.nimbusvault.entity.FileShare;

public interface FileShareRepository extends JpaRepository<FileShare, UUID> {

    boolean existsByFile_IdAndSharedWith_Id(
            UUID fileId, UUID sharedWithId);

    List<FileShare> findBySharedWith_Id(UUID userId);

    List<FileShare> findByOwner_Id(UUID ownerId);

    Optional<FileShare> findByIdAndSharedWith_Id(
            UUID shareId, UUID userId);

    Optional<FileShare> findByIdAndOwner_Id(
            UUID shareId, UUID ownerId);

    Optional<FileShare> findByFile_IdAndSharedWith_Id(
            UUID fileId, UUID sharedWithId);

    // Delete all private shares associated with a file
    void deleteByFile_Id(UUID fileId);
    
    long countByOwner_Id(UUID ownerId);
}
