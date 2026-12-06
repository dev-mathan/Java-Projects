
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
            UUID userId, Pageable pageable);

    // Get a specific active file owned by the user
    Optional<FileEntity> findByIdAndUser_IdAndIsDeletedFalse(
            UUID fileId, UUID userId);

    // Search only active files
    Page<FileEntity> findByUser_IdAndIsDeletedFalseAndFileNameContainingIgnoreCase(
            UUID userId, String fileName, Pageable pageable);

    // Get deleted files (Trash)
    Page<FileEntity> findByUser_IdAndIsDeletedTrue(
            UUID userId, Pageable pageable);

    // Get a specific deleted file (Restore)
    Optional<FileEntity> findByIdAndUser_IdAndIsDeletedTrue(
            UUID fileId, UUID userId);

    // Find expired deleted files
    List<FileEntity> findByIsDeletedTrueAndDeletedAtBefore(
            LocalDateTime cutoffDate);

    // Get active files inside a specific folder
    Page<FileEntity> findByUser_IdAndFolder_IdAndIsDeletedFalse(
            UUID userId,
            UUID folderId,
            Pageable pageable);

    // Get active files in the root directory
    Page<FileEntity> findByUser_IdAndFolderIsNullAndIsDeletedFalse(
            UUID userId,
            Pageable pageable);

    // Check whether a folder contains active files
    boolean existsByUser_IdAndFolder_IdAndIsDeletedFalse(
            UUID userId,
            UUID folderId);

    // Check whether a folder contains ANY files, including Trash
    boolean existsByUser_IdAndFolder_Id(
            UUID userId,
            UUID folderId);

    // Find a specific active file inside a folder
    Optional<FileEntity> findByIdAndUser_IdAndFolder_IdAndIsDeletedFalse(
            UUID fileId,
            UUID userId,
            UUID folderId);
    
    long countByUser_IdAndIsDeletedFalse(UUID userId);
}
