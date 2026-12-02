
package com.mathan.nimbusvault.repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import com.mathan.nimbusvault.entity.FileEntity;

public interface FileRepository extends JpaRepository<FileEntity, UUID> {

    // Get only active files
    Page<FileEntity> findByUser_IdAndIsDeletedFalse(
            UUID userId,
            Pageable pageable
    );

    // Get a specific active file owned by the user
    Optional<FileEntity> findByIdAndUser_IdAndIsDeletedFalse(
            UUID fileId,
            UUID userId
    );

    // Search only active files
    Page<FileEntity> findByUser_IdAndIsDeletedFalseAndFileNameContainingIgnoreCase(
            UUID userId,
            String fileName,
            Pageable pageable
    );

    // Get deleted files (for Trash API)
    Page<FileEntity> findByUser_IdAndIsDeletedTrue(
            UUID userId,
            Pageable pageable
    );

    // Get a specific deleted file (for Restore API)
    Optional<FileEntity> findByIdAndUser_IdAndIsDeletedTrue(
            UUID fileId,
            UUID userId
    );
    
    List<FileEntity> findByIsDeletedTrueAndDeletedAtBefore(
            LocalDateTime cutoffDate);
}
