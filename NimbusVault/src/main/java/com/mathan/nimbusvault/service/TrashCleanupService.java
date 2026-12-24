
package com.mathan.nimbusvault.service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import com.mathan.nimbusvault.entity.FileEntity;
import com.mathan.nimbusvault.entity.User;
import com.mathan.nimbusvault.repository.FileRepository;
import com.mathan.nimbusvault.repository.FileShareRepository;
import com.mathan.nimbusvault.repository.PublicFileShareRepository;
import com.mathan.nimbusvault.repository.UserRepository;

import lombok.extern.slf4j.Slf4j;

@Service
@Slf4j
public class TrashCleanupService {

    private final FileRepository fileRepository;
    private final FileShareRepository fileShareRepository;
    private final PublicFileShareRepository publicFileShareRepository;
    private final UserRepository userRepository;
    private final StorageService storageService;
    private final TransactionTemplate transactionTemplate;

    public TrashCleanupService(
            FileRepository fileRepository,
            FileShareRepository fileShareRepository,
            PublicFileShareRepository publicFileShareRepository,
            UserRepository userRepository,
            StorageService storageService,
            PlatformTransactionManager transactionManager) {

        this.fileRepository = fileRepository;
        this.fileShareRepository = fileShareRepository;
        this.publicFileShareRepository = publicFileShareRepository;
        this.userRepository = userRepository;
        this.storageService = storageService;

        this.transactionTemplate =
                new TransactionTemplate(transactionManager);
    }

    // Automatically delete files older than 30 days at 2 AM IST
    @Scheduled(cron = "0 0 2 * * *", zone = "Asia/Kolkata")
    public void permanentlyDeleteExpiredFiles() {

        LocalDateTime expiryDate = LocalDateTime.now().minusDays(30);

        List<FileEntity> expiredFiles =
                fileRepository.findByIsDeletedTrueAndDeletedAtBefore(expiryDate);

        log.info("Found {} expired files in Trash", expiredFiles.size());

        for (FileEntity expiredFile : expiredFiles) {

            UUID fileId = expiredFile.getId();

            try {

                transactionTemplate.executeWithoutResult(status -> {

                    FileEntity file = fileRepository.findById(fileId)
                            .orElse(null);

                    if (file == null
                            || !file.isDeleted()
                            || file.getDeletedAt() == null
                            || !file.getDeletedAt().isBefore(expiryDate)) {
                        return;
                    }

                    // Delete the actual file from MinIO
                    storageService.deleteFile(file.getObjectName());

                    // Delete related private shares
                    fileShareRepository.deleteByFile_Id(fileId);

                    // Delete related public share links
                    publicFileShareRepository.deleteByFile_Id(fileId);

                    // Get the file owner
                    User user = file.getUser();

                    // Update user's storage usage
                    long updatedStorage = Math.max(
                            0L,
                            user.getStorageUsed() - file.getSize());

                    user.setStorageUsed(updatedStorage);

                    userRepository.save(user);

                    // Delete file record from PostgreSQL
                    fileRepository.delete(file);

                    log.info(
                            "Permanently deleted expired file: {}",
                            file.getFileName());
                });

            } catch (Exception e) {

                log.error(
                        "Failed to permanently delete expired file ID: {}",
                        fileId,
                        e);
            }
        }
    }
}
