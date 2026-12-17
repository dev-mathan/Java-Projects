
import { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import apiRequest from '../services/api';
import './MyFiles.css';

function MyFiles() {
    const [folders, setFolders] = useState([]);
    const [files, setFiles] = useState([]);
    const [currentFolder, setCurrentFolder] = useState(null);
    const [folderHistory, setFolderHistory] = useState([]);

    const [loading, setLoading] = useState(true);
    const [error, setError] = useState('');
    const [message, setMessage] = useState('');
    const [uploading, setUploading] = useState(false);

    // Create Folder Modal
    const [showFolderModal, setShowFolderModal] = useState(false);
    const [newFolderName, setNewFolderName] = useState('');
    const [creatingFolder, setCreatingFolder] = useState(false);

    useEffect(() => {
        loadContents();
    }, [currentFolder]);

    // Load folders and files
    async function loadContents() {
        try {
            setLoading(true);
            setError('');

            if (currentFolder) {
                const [folderData, fileData] = await Promise.all([
                    apiRequest(`/folders/${currentFolder.id}/subfolders`),
                    apiRequest(`/folders/${currentFolder.id}/files?page=0&size=100`)
                ]);

                setFolders(folderData || []);
                setFiles(fileData.content || []);
            } else {
                const [folderData, fileData] = await Promise.all([
                    apiRequest('/folders'),
                    apiRequest('/files?page=0&size=100')
                ]);

                setFolders(folderData || []);

                setFiles(
                    (fileData.content || []).filter(
                        file => file.folderId === null
                    )
                );
            }
        } catch (err) {
            setError(err.message || 'Unable to load files.');
        } finally {
            setLoading(false);
        }
    }

    // Open Create Folder Modal
    function openFolderModal() {
        setNewFolderName('');
        setError('');
        setShowFolderModal(true);
    }

    // Close Create Folder Modal
    function closeFolderModal() {
        if (creatingFolder) return;

        setShowFolderModal(false);
        setNewFolderName('');
        setError('');
    }

    // Create Folder
    async function createFolder(event) {
        event.preventDefault();

        if (!newFolderName.trim()) {
            setError('Folder name is required.');
            return;
        }

        try {
            setCreatingFolder(true);
            setError('');

            await apiRequest('/folders', {
                method: 'POST',
                headers: {
                    'Content-Type': 'application/json'
                },
                body: JSON.stringify({
                    folderName: newFolderName.trim(),
                    parentFolderId: currentFolder?.id || null
                })
            });

            setShowFolderModal(false);
            setNewFolderName('');

            await loadContents();

            setMessage('Folder created successfully.');
        } catch (err) {
            setError(err.message || 'Unable to create folder.');
        } finally {
            setCreatingFolder(false);
        }
    }

    // Upload File
    async function uploadFile(event) {
        const selectedFile = event.target.files[0];

        if (!selectedFile) return;

        try {
            setUploading(true);
            setError('');
            setMessage('');

            const formData = new FormData();
            formData.append('file', selectedFile);

            if (currentFolder) {
                formData.append('folderId', currentFolder.id);
            }

            await apiRequest('/files', {
                method: 'POST',
                body: formData
            });

            await loadContents();

            setMessage('File uploaded successfully.');
        } catch (err) {
            setError(err.message || 'Unable to upload file.');
        } finally {
            setUploading(false);
            event.target.value = '';
        }
    }

    // Download File
    async function downloadFile(file) {
        try {
            const response = await apiRequest(
                `/files/${file.id}/download`
            );

            const blob = await response.blob();
            const url = window.URL.createObjectURL(blob);

            const link = document.createElement('a');
            link.href = url;
            link.download = file.fileName;

            document.body.appendChild(link);
            link.click();
            link.remove();

            window.URL.revokeObjectURL(url);
        } catch (err) {
            setError(err.message || 'Unable to download file.');
        }
    }

    // Rename File
    async function renameFile(file) {
        const newFileName = window.prompt(
            'Enter the new file name:',
            file.fileName
        );

        if (!newFileName || !newFileName.trim()) return;

        try {
            await apiRequest(
                `/files/${file.id}/rename?newFileName=${encodeURIComponent(newFileName.trim())}`,
                { method: 'PUT' }
            );

            await loadContents();
            setMessage('File renamed successfully.');
        } catch (err) {
            setError(err.message || 'Unable to rename file.');
        }
    }

    // Delete File
    async function deleteFile(file) {
        const confirmed = window.confirm(
            `Move "${file.fileName}" to trash?`
        );

        if (!confirmed) return;

        try {
            await apiRequest(`/files/${file.id}`, {
                method: 'DELETE'
            });

            await loadContents();
            setMessage('File moved to trash.');
        } catch (err) {
            setError(err.message || 'Unable to delete file.');
        }
    }

    // Open Folder
    function openFolder(folder) {
        setFolderHistory(previous => [
            ...previous,
            currentFolder
        ]);

        setCurrentFolder(folder);
        setMessage('');
        setError('');
    }

    // Navigate Back to Previous Folder
    function goBack() {
        if (folderHistory.length === 0) {
            setCurrentFolder(null);
            return;
        }

        const previousFolder =
            folderHistory[folderHistory.length - 1];

        setFolderHistory(previous =>
            previous.slice(0, -1)
        );

        setCurrentFolder(previousFolder);
        setMessage('');
        setError('');
    }

    // Navigate to Root Folder
    function goToRoot() {
        setCurrentFolder(null);
        setFolderHistory([]);
        setMessage('');
        setError('');
    }

    // Format File Size
    function formatSize(bytes) {
        if (!bytes) return '0 Bytes';

        const units = ['Bytes', 'KB', 'MB', 'GB', 'TB'];

        const index = Math.min(
            Math.floor(Math.log(bytes) / Math.log(1024)),
            units.length - 1
        );

        return `${(bytes / Math.pow(1024, index)).toFixed(2)} ${units[index]}`;
    }

    return (
        <div className="my-files-page">

            {/* Google Drive Style Back Arrow */}
            <Link
                to="/user/dashboard"
                className="my-files-back"
                title="Back to Dashboard"
                aria-label="Back to Dashboard"
            >
                <svg
                    viewBox="0 0 24 24"
                    width="24"
                    height="24"
                    fill="none"
                    stroke="currentColor"
                    strokeWidth="2"
                    strokeLinecap="round"
                    strokeLinejoin="round"
                    aria-hidden="true"
                >
                    <path d="M19 12H5" />
                    <path d="M12 19l-7-7 7-7" />
                </svg>
            </Link>

            {/* Page Header */}
            <header className="my-files-header">

                <div>
                    <h1>My Files</h1>
                    <p>
                        Manage your files and folders in NimbusVault.
                    </p>
                </div>

                <div className="my-files-actions">

                    <button
                        onClick={openFolderModal}
                        className="create-folder-btn"
                    >
                        + New Folder
                    </button>

                    <label className="upload-file-btn">
                        {uploading ? 'Uploading...' : '+ Upload File'}

                        <input
                            type="file"
                            onChange={uploadFile}
                            disabled={uploading}
                            hidden
                        />
                    </label>

                </div>

            </header>

            {/* Create Folder Modal */}
            {showFolderModal && (
                <div
                    className="folder-modal-overlay"
                    onClick={closeFolderModal}
                >
                    <div
                        className="folder-modal"
                        onClick={event => event.stopPropagation()}
                    >
                        <h2>New folder</h2>

                        <form onSubmit={createFolder}>

                            <input
                                type="text"
                                placeholder="Untitled folder"
                                value={newFolderName}
                                onChange={event =>
                                    setNewFolderName(event.target.value)
                                }
                                maxLength={255}
                                autoFocus
                                required
                            />

                            {error && (
                                <p className="files-error">
                                    {error}
                                </p>
                            )}

                            <div className="folder-modal-actions">

                                <button
                                    type="button"
                                    className="folder-cancel-btn"
                                    onClick={closeFolderModal}
                                    disabled={creatingFolder}
                                >
                                    Cancel
                                </button>

                                <button
                                    type="submit"
                                    className="folder-create-btn"
                                    disabled={creatingFolder}
                                >
                                    {creatingFolder ? 'Creating...' : 'Create'}
                                </button>

                            </div>

                        </form>
                    </div>
                </div>
            )}

            {/* Breadcrumb */}
            <div className="my-files-breadcrumb">

                <button onClick={goToRoot}>
                    My Files
                </button>

                {currentFolder && (
                    <>
                        <span>/</span>
                        <strong>{currentFolder.folderName}</strong>
                    </>
                )}

            </div>

            {/* Previous Folder Navigation */}
            {currentFolder && (
                <button
                    className="back-folder-btn"
                    onClick={goBack}
                >
                    ← Back
                </button>
            )}

            {/* Success Message */}
            {message && (
                <p className="files-success">
                    {message}
                </p>
            )}

            {/* Error Message */}
            {!showFolderModal && error && (
                <p className="files-error" role="alert">
                    {error}
                </p>
            )}

            {/* Loading */}
            {loading ? (
                <p className="files-loading">
                    Loading your files...
                </p>
            ) : (
                <>

                    {/* Folders Section */}
                    <section className="files-section">

                        <h2>Folders</h2>

                        {folders.length === 0 ? (
                            <p className="files-empty">
                                No folders found.
                            </p>
                        ) : (
                            <div className="files-grid">

                                {folders.map(folder => (
                                    <button
                                        className="folder-card"
                                        key={folder.id}
                                        onClick={() => openFolder(folder)}
                                    >
                                        <span className="folder-icon">
                                            📁
                                        </span>

                                        <span>
                                            {folder.folderName}
                                        </span>

                                        <span className="folder-open">
                                            Open →
                                        </span>
                                    </button>
                                ))}

                            </div>
                        )}

                    </section>

                    {/* Files Section */}
                    <section className="files-section">

                        <h2>Files</h2>

                        {files.length === 0 ? (
                            <p className="files-empty">
                                No files found.
                            </p>
                        ) : (
                            <div className="files-table-wrapper">

                                <table className="files-table">

                                    <thead>
                                        <tr>
                                            <th>File Name</th>
                                            <th>Size</th>
                                            <th>Created At</th>
                                            <th>Actions</th>
                                        </tr>
                                    </thead>

                                    <tbody>

                                        {files.map(file => (
                                            <tr key={file.id}>

                                                <td>
                                                    📄 {file.fileName}
                                                </td>

                                                <td>
                                                    {formatSize(file.size)}
                                                </td>

                                                <td>
                                                    {file.createdAt
                                                        ? new Date(file.createdAt).toLocaleDateString()
                                                        : '-'}
                                                </td>

                                                <td className="file-actions">

                                                    <button
                                                        onClick={() => downloadFile(file)}
                                                    >
                                                        Download
                                                    </button>

                                                    <button
                                                        onClick={() => renameFile(file)}
                                                    >
                                                        Rename
                                                    </button>

                                                    <button
                                                        className="delete-file-btn"
                                                        onClick={() => deleteFile(file)}
                                                    >
                                                        Delete
                                                    </button>

                                                </td>

                                            </tr>
                                        ))}

                                    </tbody>

                                </table>

                            </div>
                        )}

                    </section>

                </>
            )}

        </div>
    );
}

export default MyFiles;
