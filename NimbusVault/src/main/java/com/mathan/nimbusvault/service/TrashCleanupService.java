
package com.mathan.nimbusvault.service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.mathan.nimbusvault.entity.FileEntity;
import com.mathan.nimbusvault.entity.User;
import com.mathan.nimbusvault.repository.FileRepository;
import com.mathan.nimbusvault.repository.UserRepository;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Service
@RequiredArgsConstructor
@Slf4j
public class TrashCleanupService {

    private final FileRepository fileRepository;
    private final UserRepository userRepository;
    private final StorageService storageService;

    // Automatically clean Trash every day at 2:00 AM
    @Scheduled(cron = "0 0 2 * * *", zone = "Asia/Kolkata")
    @Transactional
    public void cleanupOldTrashFiles() {

        LocalDateTime cutoffDate = LocalDateTime.now().minusDays(30);

        List<FileEntity> oldTrashFiles =
                fileRepository.findByIsDeletedTrueAndDeletedAtBefore(cutoffDate);

        for (FileEntity file : oldTrashFiles) {

            try {
                // 1. Delete actual file from MinIO
                storageService.deleteFile(file.getObjectName());

                // 2. Find file owner
                UUID userId = file.getUser().getId();

                User user = userRepository.findById(userId)
                        .orElseThrow(() ->
                                new IllegalArgumentException("User not found"));

                // 3. Reduce storage usage
                long updatedStorage = Math.max(
                        0L,
                        user.getStorageUsed() - file.getSize()
                );

                user.setStorageUsed(updatedStorage);
                userRepository.save(user);

                // 4. Delete file record from PostgreSQL
                fileRepository.delete(file);

                log.info("Permanently deleted old Trash file: {}",
                        file.getFileName());

            } catch (Exception e) {

                log.error("Failed to delete old Trash file: {}",
                        file.getFileName(), e);
            }
        }

        log.info("Trash cleanup completed. Files found: {}",
                oldTrashFiles.size());
    }
 // Temporary manual testing method
    public void testCleanup() {
        cleanupOldTrashFiles();
    }
}
