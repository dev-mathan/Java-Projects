
package com.mathan.nimbusvault.service;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.*;

import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.web.multipart.MultipartFile;

import com.mathan.nimbusvault.entity.User;
import com.mathan.nimbusvault.repository.FileRepository;
import com.mathan.nimbusvault.repository.FileShareRepository;
import com.mathan.nimbusvault.repository.FolderRepository;
import com.mathan.nimbusvault.repository.PublicFileShareRepository;
import com.mathan.nimbusvault.repository.UserRepository;
import com.mathan.nimbusvault.mapper.FileMapper;

@ExtendWith(MockitoExtension.class)
class FileServiceTest {

    @Mock
    private StorageService storageService;

    @Mock
    private FileRepository fileRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private FolderRepository folderRepository;

    @Mock
    private FileMapper fileMapper;

    @Mock
    private FileShareRepository fileShareRepository;

    @Mock
    private PublicFileShareRepository publicFileShareRepository;

    @Mock
    private ActivityLogService activityLogService;

    @InjectMocks
    private FileService fileService;

    @Test
    void uploadFile_shouldThrowException_whenFileIsNull() {

        UUID userId = UUID.randomUUID();

        assertThrows(
                IllegalArgumentException.class,
                () -> fileService.uploadFile(null, userId, null)
        );

        verifyNoInteractions(userRepository, storageService);
    }

    @Test
    void uploadFile_shouldThrowException_whenFileIsEmpty() {

        UUID userId = UUID.randomUUID();

        MultipartFile file = mock(MultipartFile.class);

        when(file.isEmpty()).thenReturn(true);

        assertThrows(
                IllegalArgumentException.class,
                () -> fileService.uploadFile(file, userId, null)
        );

        verifyNoInteractions(userRepository, storageService);
    }

    @Test
    void uploadFile_shouldThrowException_whenQuotaExceeded() {

        UUID userId = UUID.randomUUID();

        MultipartFile file = mock(MultipartFile.class);
        User user = mock(User.class);

        when(file.isEmpty()).thenReturn(false);
        when(file.getSize()).thenReturn(100L);

        when(userRepository.findById(userId))
                .thenReturn(Optional.of(user));

        when(user.getStorageLimit()).thenReturn(1000L);
        when(user.getStorageUsed()).thenReturn(950L);

        assertThrows(
                IllegalArgumentException.class,
                () -> fileService.uploadFile(file, userId, null)
        );

        verifyNoInteractions(storageService);
        verify(fileRepository, never()).save(any());
    }

    @Test
    void getFileDetails_shouldThrowException_whenFileNotFound() {

        UUID fileId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();

        when(fileRepository.findByIdAndUser_IdAndIsDeletedFalse(
                fileId, userId))
                .thenReturn(Optional.empty());

        assertThrows(
                IllegalArgumentException.class,
                () -> fileService.getFileDetails(fileId, userId)
        );
    }

    @Test
    void renameFile_shouldThrowException_whenFileNameIsEmpty() {

        UUID fileId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();

        assertThrows(
                IllegalArgumentException.class,
                () -> fileService.renameFile(fileId, userId, " ")
        );

        verifyNoInteractions(fileRepository);
    }

    @Test
    void searchUserFiles_shouldThrowException_whenSearchNameIsEmpty() {

        UUID userId = UUID.randomUUID();

        assertThrows(
                IllegalArgumentException.class,
                () -> fileService.searchUserFiles(userId, " ", null)
        );

        verifyNoInteractions(fileRepository);
    }
}
