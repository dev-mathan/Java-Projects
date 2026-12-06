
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

import com.mathan.nimbusvault.dto.request.FolderRequest;
import com.mathan.nimbusvault.entity.FolderEntity;
import com.mathan.nimbusvault.entity.User;
import com.mathan.nimbusvault.mapper.FileMapper;
import com.mathan.nimbusvault.repository.FileRepository;
import com.mathan.nimbusvault.repository.FolderRepository;
import com.mathan.nimbusvault.repository.UserRepository;

@ExtendWith(MockitoExtension.class)
class FolderServiceTest {

    @Mock
    private FolderRepository folderRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private FileRepository fileRepository;

    @Mock
    private FileMapper fileMapper;

    @InjectMocks
    private FolderService folderService;

    @Test
    void createFolder_shouldThrowException_whenUserNotFound() {

        UUID userId = UUID.randomUUID();
        FolderRequest request = mock(FolderRequest.class);

        when(userRepository.findById(userId))
                .thenReturn(Optional.empty());

        assertThrows(
                IllegalArgumentException.class,
                () -> folderService.createFolder(request, userId)
        );

        verifyNoInteractions(folderRepository);
    }

    @Test
    void createFolder_shouldThrowException_whenFolderAlreadyExists() {

        UUID userId = UUID.randomUUID();

        User user = mock(User.class);
        FolderRequest request = mock(FolderRequest.class);

        when(userRepository.findById(userId))
                .thenReturn(Optional.of(user));

        when(request.getParentFolderId()).thenReturn(null);
        when(request.getFolderName()).thenReturn("Documents");

        when(folderRepository
                .existsByUser_IdAndParentFolderIsNullAndFolderNameIgnoreCase(
                        userId, "Documents"))
                .thenReturn(true);

        assertThrows(
                IllegalArgumentException.class,
                () -> folderService.createFolder(request, userId)
        );

        verify(folderRepository, never()).save(any());
    }

    @Test
    void getSubFolders_shouldThrowException_whenParentFolderNotFound() {

        UUID userId = UUID.randomUUID();
        UUID parentFolderId = UUID.randomUUID();

        when(folderRepository.findByIdAndUser_Id(parentFolderId, userId))
                .thenReturn(Optional.empty());

        assertThrows(
                IllegalArgumentException.class,
                () -> folderService.getSubFolders(parentFolderId, userId)
        );
    }

    @Test
    void renameFolder_shouldThrowException_whenFolderNotFound() {

        UUID userId = UUID.randomUUID();
        UUID folderId = UUID.randomUUID();

        when(folderRepository.findByIdAndUser_Id(folderId, userId))
                .thenReturn(Optional.empty());

        assertThrows(
                IllegalArgumentException.class,
                () -> folderService.renameFolder(
                        folderId, "New Folder", userId)
        );
    }

    @Test
    void renameFolder_shouldThrowException_whenNameIsEmpty() {

        UUID userId = UUID.randomUUID();
        UUID folderId = UUID.randomUUID();

        FolderEntity folder = mock(FolderEntity.class);

        when(folderRepository.findByIdAndUser_Id(folderId, userId))
                .thenReturn(Optional.of(folder));

        assertThrows(
                IllegalArgumentException.class,
                () -> folderService.renameFolder(folderId, " ", userId)
        );

        verify(folderRepository, never()).save(any());
    }

    @Test
    void deleteFolder_shouldThrowException_whenFolderHasSubFolders() {

        UUID userId = UUID.randomUUID();
        UUID folderId = UUID.randomUUID();

        FolderEntity folder = mock(FolderEntity.class);

        when(folderRepository.findByIdAndUser_Id(folderId, userId))
                .thenReturn(Optional.of(folder));

        when(folderRepository.findByUser_IdAndParentFolder_Id(
                userId, folderId))
                .thenReturn(java.util.List.of(mock(FolderEntity.class)));

        assertThrows(
                IllegalArgumentException.class,
                () -> folderService.deleteFolder(folderId, userId)
        );

        verify(folderRepository, never()).delete(any());
    }

    @Test
    void deleteFolder_shouldThrowException_whenFolderHasFiles() {

        UUID userId = UUID.randomUUID();
        UUID folderId = UUID.randomUUID();

        FolderEntity folder = mock(FolderEntity.class);

        when(folderRepository.findByIdAndUser_Id(folderId, userId))
                .thenReturn(Optional.of(folder));

        when(folderRepository.findByUser_IdAndParentFolder_Id(
                userId, folderId))
                .thenReturn(java.util.List.of());

        when(fileRepository.existsByUser_IdAndFolder_Id(userId, folderId))
                .thenReturn(true);

        assertThrows(
                IllegalArgumentException.class,
                () -> folderService.deleteFolder(folderId, userId)
        );

        verify(folderRepository, never()).delete(any());
    }

    @Test
    void getFilesInsideFolder_shouldThrowException_whenPaginationIsInvalid() {

        UUID userId = UUID.randomUUID();
        UUID folderId = UUID.randomUUID();

        FolderEntity folder = mock(FolderEntity.class);

        when(folderRepository.findByIdAndUser_Id(folderId, userId))
                .thenReturn(Optional.of(folder));

        assertThrows(
                IllegalArgumentException.class,
                () -> folderService.getFilesInsideFolder(
                        folderId, userId, -1, 10)
        );

        verifyNoInteractions(fileRepository);
    }
}
