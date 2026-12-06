
package com.mathan.nimbusvault.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.mathan.nimbusvault.dto.response.DashboardStatsResponse;
import com.mathan.nimbusvault.entity.User;
import com.mathan.nimbusvault.exception.ResourceNotFoundException;
import com.mathan.nimbusvault.repository.FileRepository;
import com.mathan.nimbusvault.repository.FileShareRepository;
import com.mathan.nimbusvault.repository.UserRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class DashboardService {

    private final UserRepository userRepository;
    private final FileRepository fileRepository;
    private final FileShareRepository fileShareRepository;

    @Transactional(readOnly = true)
    public DashboardStatsResponse getDashboardStats(String email) {

        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "User not found"));

        Long totalFiles =
                fileRepository.countByUser_IdAndIsDeletedFalse(user.getId());

        Long storageUsed = user.getStorageUsed();

        Long sharedCount =
                fileShareRepository.countByOwner_Id(user.getId());

        return new DashboardStatsResponse(
                totalFiles,
                storageUsed,
                sharedCount
        );
    }
}
