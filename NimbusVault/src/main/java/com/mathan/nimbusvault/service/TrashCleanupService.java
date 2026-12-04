
package com.mathan.nimbusvault.service;

import java.time.LocalDateTime;
import java.util.List;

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

    // Automatically delete files older than 30 days at 2 AM
    @Scheduled(cron = "0 0 2 * * *", zone = "Asia/Kolkata")
    @Transactional
    public void permanentlyDeleteExpiredFiles() {

        LocalDateTime expiryDate = LocalDateTime.now().minusDays(30);

        List<FileEntity> expiredFiles =
                fileRepository.findByIsDeletedTrueAndDeletedAtBefore(expiryDate);

        for (FileEntity file : expiredFiles) {

            try {
                // Delete the actual file from MinIO
                storageService.deleteFile(file.getObjectName());

                // Get the file owner
                User user = file.getUser();

                // Reduce the user's storage usage
                long updatedStorage =
                        Math.max(0L, user.getStorageUsed() - file.getSize());

                user.setStorageUsed(updatedStorage);

                // Save updated storage usage
                userRepository.save(user);

                // Delete the file record from PostgreSQL
                fileRepository.delete(file);

                log.info(
                        "Permanently deleted expired file: {}",
                        file.getFileName());

            } catch (Exception e) {

                log.error(
                        "Failed to delete expired file: {}",
                        file.getFileName(),
                        e);
            }
        }
    }
}
