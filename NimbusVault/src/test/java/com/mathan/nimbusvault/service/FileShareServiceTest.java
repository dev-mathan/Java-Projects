
package com.mathan.nimbusvault.service;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.*;

import java.io.ByteArrayInputStream;
import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.mathan.nimbusvault.dto.request.ShareFileRequest;
import com.mathan.nimbusvault.entity.FileEntity;
import com.mathan.nimbusvault.entity.FileShare;
import com.mathan.nimbusvault.entity.User;
import com.mathan.nimbusvault.repository.FileRepository;
import com.mathan.nimbusvault.repository.FileShareRepository;
import com.mathan.nimbusvault.repository.UserRepository;

@ExtendWith(MockitoExtension.class)
class FileShareServiceTest {

    @Mock
    private FileShareRepository fileShareRepository;

    @Mock
    private FileRepository fileRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private StorageService storageService;

    @Mock
    private MailService mailService;

    @Mock
    private ActivityLogService activityLogService;

    @InjectMocks
    private FileShareService fileShareService;

    @Test
    void shareFile_shouldThrowException_whenSharingWithSelf() {

        UUID ownerId = UUID.randomUUID();

        ShareFileRequest request = mock(ShareFileRequest.class);

        when(request.getSharedWithUserId()).thenReturn(ownerId);

        assertThrows(
                IllegalArgumentException.class,
                () -> fileShareService.shareFile(
                        UUID.randomUUID(), ownerId, request)
        );

        verifyNoInteractions(fileRepository, userRepository);
    }

    @Test
    void shareFile_shouldThrowException_whenPermissionIsInvalid() {

        UUID ownerId = UUID.randomUUID();

        ShareFileRequest request = mock(ShareFileRequest.class);

        when(request.getSharedWithUserId())
                .thenReturn(UUID.randomUUID());

        when(request.getPermission()).thenReturn("INVALID");

        assertThrows(
                IllegalArgumentException.class,
                () -> fileShareService.shareFile(
                        UUID.randomUUID(), ownerId, request)
        );

        verifyNoInteractions(fileRepository, userRepository);
    }

    @Test
    void shareFile_shouldThrowException_whenFileNotFound() {

        UUID ownerId = UUID.randomUUID();
        UUID fileId = UUID.randomUUID();

        ShareFileRequest request = mock(ShareFileRequest.class);

        when(request.getSharedWithUserId())
                .thenReturn(UUID.randomUUID());

        when(request.getPermission()).thenReturn("VIEW");

        when(fileRepository.findByIdAndUser_IdAndIsDeletedFalse(
                fileId, ownerId))
                .thenReturn(Optional.empty());

        assertThrows(
                IllegalArgumentException.class,
                () -> fileShareService.shareFile(fileId, ownerId, request)
        );
    }

    @Test
    void shareFile_shouldThrowException_whenAlreadyShared() {

        UUID ownerId = UUID.randomUUID();
        UUID fileId = UUID.randomUUID();
        UUID receiverId = UUID.randomUUID();

        ShareFileRequest request = mock(ShareFileRequest.class);
        FileEntity file = mock(FileEntity.class);
        User receiver = mock(User.class);

        when(request.getSharedWithUserId()).thenReturn(receiverId);
        when(request.getPermission()).thenReturn("VIEW");

        when(fileRepository.findByIdAndUser_IdAndIsDeletedFalse(
                fileId, ownerId))
                .thenReturn(Optional.of(file));

        when(userRepository.findById(receiverId))
                .thenReturn(Optional.of(receiver));

        when(receiver.getId()).thenReturn(receiverId);

        when(fileShareRepository.existsByFile_IdAndSharedWith_Id(
                fileId, receiverId))
                .thenReturn(true);

        assertThrows(
                IllegalArgumentException.class,
                () -> fileShareService.shareFile(fileId, ownerId, request)
        );

        verify(fileShareRepository, never()).save(any());
    }

    @Test
    void downloadSharedFile_shouldThrowException_whenPermissionIsView() {

        UUID shareId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();

        FileShare share = mock(FileShare.class);

        when(fileShareRepository.findByIdAndSharedWith_Id(
                shareId, userId))
                .thenReturn(Optional.of(share));

        when(share.getPermission()).thenReturn("VIEW");

        assertThrows(
                IllegalArgumentException.class,
                () -> fileShareService.downloadSharedFile(shareId, userId)
        );

        verifyNoInteractions(storageService);
    }

    @Test
    void downloadSharedFile_shouldThrowException_whenFileIsDeleted() {

        UUID shareId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();

        FileShare share = mock(FileShare.class);
        FileEntity file = mock(FileEntity.class);

        when(fileShareRepository.findByIdAndSharedWith_Id(
                shareId, userId))
                .thenReturn(Optional.of(share));

        when(share.getPermission()).thenReturn("DOWNLOAD");
        when(share.getFile()).thenReturn(file);
        when(file.isDeleted()).thenReturn(true);

        assertThrows(
                IllegalArgumentException.class,
                () -> fileShareService.downloadSharedFile(shareId, userId)
        );

        verifyNoInteractions(storageService);
    }

    @Test
    void downloadSharedFile_shouldReturnDownload_whenPermissionIsDownload() throws Exception {

        UUID shareId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();

        FileShare share = mock(FileShare.class);
        FileEntity file = mock(FileEntity.class);
        User receiver = mock(User.class);

        when(fileShareRepository.findByIdAndSharedWith_Id(
                shareId, userId))
                .thenReturn(Optional.of(share));

        when(share.getPermission()).thenReturn("DOWNLOAD");
        when(share.getFile()).thenReturn(file);
        when(share.getSharedWith()).thenReturn(receiver);

        when(file.isDeleted()).thenReturn(false);
        when(file.getObjectName()).thenReturn("test-object");
        when(file.getFileName()).thenReturn("test.pdf");
        when(file.getContentType()).thenReturn("application/pdf");
        when(file.getSize()).thenReturn(100L);

        when(storageService.downloadFile("test-object"))
                .thenReturn(new ByteArrayInputStream(new byte[]{1, 2, 3}));

        var response = fileShareService.downloadSharedFile(shareId, userId);

        assertNotNull(response);

        verify(storageService).downloadFile("test-object");

        verify(activityLogService).logActivity(
                eq(receiver),
                any(),
                eq("Downloaded shared file: test.pdf")
        );
    }

    @Test
    void revokeShare_shouldThrowException_whenShareNotFound() {

        UUID shareId = UUID.randomUUID();
        UUID ownerId = UUID.randomUUID();

        when(fileShareRepository.findByIdAndOwner_Id(
                shareId, ownerId))
                .thenReturn(Optional.empty());

        assertThrows(
                IllegalArgumentException.class,
                () -> fileShareService.revokeShare(shareId, ownerId)
        );

        verify(fileShareRepository, never()).delete(any());
    }
}
