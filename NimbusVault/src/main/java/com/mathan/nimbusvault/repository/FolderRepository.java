package com.mathan.nimbusvault.repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import com.mathan.nimbusvault.entity.FolderEntity;

public interface FolderRepository extends JpaRepository<FolderEntity, UUID> {

    // Get all root folders belonging to a user
    List<FolderEntity> findByUser_IdAndParentFolderIsNull(UUID userId);

    // Get folders inside a parent folder
    List<FolderEntity> findByUser_IdAndParentFolder_Id(
            UUID userId,
            UUID parentFolderId
    );

    // Find a specific folder owned by a user
    Optional<FolderEntity> findByIdAndUser_Id(
            UUID folderId,
            UUID userId
    );

    // Check whether a folder name already exists in the same location
    boolean existsByUser_IdAndParentFolder_IdAndFolderNameIgnoreCase(
            UUID userId,
            UUID parentFolderId,
            String folderName
    );

    // Check whether a root folder name already exists
    boolean existsByUser_IdAndParentFolderIsNullAndFolderNameIgnoreCase(
            UUID userId,
            String folderName
    );
}