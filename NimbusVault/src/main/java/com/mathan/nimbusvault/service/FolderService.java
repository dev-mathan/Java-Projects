
package com.mathan.nimbusvault.service;

import java.util.List;
import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.mathan.nimbusvault.dto.request.FolderRequest;
import com.mathan.nimbusvault.dto.response.FileResponse;
import com.mathan.nimbusvault.dto.response.FolderResponse;
import com.mathan.nimbusvault.entity.FileEntity;
import com.mathan.nimbusvault.entity.FolderEntity;
import com.mathan.nimbusvault.entity.User;
import com.mathan.nimbusvault.mapper.FileMapper;
import com.mathan.nimbusvault.repository.FileRepository;
import com.mathan.nimbusvault.repository.FolderRepository;
import com.mathan.nimbusvault.repository.UserRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class FolderService {

    private final FolderRepository folderRepository;
    private final UserRepository userRepository;
    private final FileRepository fileRepository;
    private final FileMapper fileMapper;

    // Create a new folder
    @Transactional
    public FolderResponse createFolder(FolderRequest request, UUID userId) {

        User user = userRepository.findById(userId)
                .orElseThrow(() ->
                        new IllegalArgumentException("User not found"));

        FolderEntity parentFolder = null;

        if (request.getParentFolderId() != null) {
            parentFolder = folderRepository
                    .findByIdAndUser_Id(request.getParentFolderId(), userId)
                    .orElseThrow(() ->
                            new IllegalArgumentException("Parent folder not found"));
        }

        String folderName = request.getFolderName().trim();
        boolean folderExists;

        if (parentFolder == null) {
            folderExists = folderRepository
                    .existsByUser_IdAndParentFolderIsNullAndFolderNameIgnoreCase(
                            userId, folderName);
        } else {
            folderExists = folderRepository
                    .existsByUser_IdAndParentFolder_IdAndFolderNameIgnoreCase(
                            userId, parentFolder.getId(), folderName);
        }

        if (folderExists) {
            throw new IllegalArgumentException(
                    "Folder already exists in this location");
        }

        FolderEntity folder = new FolderEntity();
        folder.setFolderName(folderName);
        folder.setUser(user);
        folder.setParentFolder(parentFolder);

        FolderEntity savedFolder = folderRepository.save(folder);

        return mapToResponse(savedFolder);
    }

    // Get root folders
    @Transactional(readOnly = true)
    public List<FolderResponse> getRootFolders(UUID userId) {

        return folderRepository
                .findByUser_IdAndParentFolderIsNull(userId)
                .stream()
                .map(this::mapToResponse)
                .toList();
    }

    // Get subfolders
    @Transactional(readOnly = true)
    public List<FolderResponse> getSubFolders(
            UUID parentFolderId, UUID userId) {

        folderRepository.findByIdAndUser_Id(parentFolderId, userId)
                .orElseThrow(() ->
                        new IllegalArgumentException("Parent folder not found"));

        return folderRepository
                .findByUser_IdAndParentFolder_Id(userId, parentFolderId)
                .stream()
                .map(this::mapToResponse)
                .toList();
    }

    // Rename folder
    @Transactional
    public FolderResponse renameFolder(
            UUID folderId, String newFolderName, UUID userId) {

        FolderEntity folder = folderRepository
                .findByIdAndUser_Id(folderId, userId)
                .orElseThrow(() ->
                        new IllegalArgumentException("Folder not found"));

        if (newFolderName == null || newFolderName.isBlank()) {
            throw new IllegalArgumentException("Folder name is required");
        }

        String folderName = newFolderName.trim();

        if (folderName.length() > 255) {
            throw new IllegalArgumentException(
                    "Folder name cannot exceed 255 characters");
        }

        UUID parentId = folder.getParentFolder() == null
                ? null
                : folder.getParentFolder().getId();

        boolean duplicate;

        if (parentId == null) {
            duplicate = folderRepository
                    .existsByUser_IdAndParentFolderIsNullAndFolderNameIgnoreCase(
                            userId, folderName);
        } else {
            duplicate = folderRepository
                    .existsByUser_IdAndParentFolder_IdAndFolderNameIgnoreCase(
                            userId, parentId, folderName);
        }

        if (duplicate && !folder.getFolderName().equalsIgnoreCase(folderName)) {
            throw new IllegalArgumentException(
                    "Folder already exists in this location");
        }

        folder.setFolderName(folderName);

        return mapToResponse(folderRepository.save(folder));
    }

    // Delete folder only when it is completely empty
    @Transactional
    public void deleteFolder(UUID folderId, UUID userId) {

        FolderEntity folder = folderRepository
                .findByIdAndUser_Id(folderId, userId)
                .orElseThrow(() ->
                        new IllegalArgumentException("Folder not found"));

        // Check whether the folder contains subfolders
        boolean hasSubFolders = !folderRepository
                .findByUser_IdAndParentFolder_Id(userId, folderId)
                .isEmpty();

        if (hasSubFolders) {
            throw new IllegalArgumentException(
                    "Cannot delete folder because it contains subfolders");
        }

        // Check all files, including files in Trash
        boolean hasFiles = fileRepository
                .existsByUser_IdAndFolder_Id(userId, folderId);

        if (hasFiles) {
            throw new IllegalArgumentException(
                    "Cannot delete folder because it contains files, including Trash files");
        }

        folderRepository.delete(folder);
    }

    // Get active files inside a specific folder
    @Transactional(readOnly = true)
    public Page<FileResponse> getFilesInsideFolder(
            UUID folderId,
            UUID userId,
            int page,
            int size) {

        // Validate folder ownership
        folderRepository.findByIdAndUser_Id(folderId, userId)
                .orElseThrow(() ->
                        new IllegalArgumentException("Folder not found"));

        // Validate pagination
        if (page < 0 || size < 1 || size > 100) {
            throw new IllegalArgumentException(
                    "Invalid pagination values");
        }

        Pageable pageable = PageRequest.of(
                page,
                size,
                Sort.by("createdAt").descending());

        Page<FileEntity> files =
                fileRepository.findByUser_IdAndFolder_IdAndIsDeletedFalse(
                        userId,
                        folderId,
                        pageable);

        return files.map(fileMapper::toResponse);
    }

    // Convert folder entity to response
    private FolderResponse mapToResponse(FolderEntity folder) {

        UUID parentId = folder.getParentFolder() == null
                ? null
                : folder.getParentFolder().getId();

        return FolderResponse.builder()
                .id(folder.getId())
                .folderName(folder.getFolderName())
                .parentFolderId(parentId)
                .createdAt(folder.getCreatedAt())
                .updatedAt(folder.getUpdatedAt())
                .build();
    }
}
