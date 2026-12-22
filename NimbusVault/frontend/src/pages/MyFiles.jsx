
import { useEffect, useMemo, useState } from 'react';
import { Link, NavLink } from 'react-router-dom';
import apiRequest from '../services/api';
import '../DashboardLayout.css';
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

    const [searchTerm, setSearchTerm] = useState('');
    const [sortOrder, setSortOrder] = useState('newest');

    // Folder modal
    const [showFolderModal, setShowFolderModal] = useState(false);
    const [newFolderName, setNewFolderName] = useState('');
    const [creatingFolder, setCreatingFolder] = useState(false);

    // Share modal
    const [showShareModal, setShowShareModal] = useState(false);
    const [selectedFile, setSelectedFile] = useState(null);
    const [shareEmail, setShareEmail] = useState('');
    const [recipient, setRecipient] = useState(null);
    const [permission, setPermission] = useState('VIEW');
    const [searchingUser, setSearchingUser] = useState(false);
    const [sharingFile, setSharingFile] = useState(false);
    const [shareError, setShareError] = useState('');

    useEffect(() => {
        loadContents();
    }, [currentFolder]);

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

    // Filter folders
    const filteredFolders = useMemo(() => {
        return folders.filter(folder =>
            folder.folderName
                ?.toLowerCase()
                .includes(searchTerm.toLowerCase())
        );
    }, [folders, searchTerm]);

    // Filter and sort files
    const filteredFiles = useMemo(() => {
        const result = files.filter(file =>
            file.fileName
                ?.toLowerCase()
                .includes(searchTerm.toLowerCase())
        );

        return [...result].sort((a, b) => {
            const dateA = new Date(a.createdAt || 0).getTime();
            const dateB = new Date(b.createdAt || 0).getTime();

            if (sortOrder === 'oldest') return dateA - dateB;

            if (sortOrder === 'name') {
                return (a.fileName || '').localeCompare(b.fileName || '');
            }

            return dateB - dateA;
        });
    }, [files, searchTerm, sortOrder]);

    // Create folder
    function openFolderModal() {
        setNewFolderName('');
        setError('');
        setShowFolderModal(true);
    }

    function closeFolderModal() {
        if (creatingFolder) return;

        setShowFolderModal(false);
        setNewFolderName('');
    }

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

    // Upload file
    async function uploadFile(event) {
        const selected = event.target.files[0];

        if (!selected) return;

        try {
            setUploading(true);
            setError('');
            setMessage('');

            const formData = new FormData();
            formData.append('file', selected);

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

    // Download file
    async function downloadFile(file) {
        try {
            const response = await apiRequest(`/files/${file.id}/download`);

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

    // Rename file
    async function renameFile(file) {
        const newFileName = window.prompt(
            'Enter the new file name:',
            file.fileName
        );

        if (!newFileName?.trim()) return;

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

    // Delete file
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

    // Share file
    function openShareModal(file) {
        setSelectedFile(file);
        setShareEmail('');
        setRecipient(null);
        setPermission('VIEW');
        setShareError('');
        setShowShareModal(true);
        setMessage('');
    }

    function closeShareModal() {
        if (searchingUser || sharingFile) return;

        setShowShareModal(false);
        setSelectedFile(null);
        setShareEmail('');
        setRecipient(null);
        setPermission('VIEW');
        setShareError('');
    }

    async function findRecipient() {
        const email = shareEmail.trim();

        if (!email) {
            setShareError('Please enter the recipient email address.');
            return;
        }

        try {
            setSearchingUser(true);
            setShareError('');
            setRecipient(null);

            const user = await apiRequest(
                `/users/lookup?email=${encodeURIComponent(email)}`
            );

            setRecipient(user);
        } catch (err) {
            setShareError(err.message || 'Unable to find this user.');
        } finally {
            setSearchingUser(false);
        }
    }

    async function shareFile() {
        if (!selectedFile || !recipient) {
            setShareError('Please find a recipient first.');
            return;
        }

        try {
            setSharingFile(true);
            setShareError('');

            await apiRequest(`/shares/files/${selectedFile.id}`, {
                method: 'POST',
                headers: {
                    'Content-Type': 'application/json'
                },
                body: JSON.stringify({
                    sharedWithUserId: recipient.id,
                    permission
                })
            });

            const sharedFileName = selectedFile.fileName;
            const recipientEmail = recipient.email;

            setShowShareModal(false);
            setSelectedFile(null);
            setShareEmail('');
            setRecipient(null);
            setPermission('VIEW');

            setMessage(
                `"${sharedFileName}" shared successfully with ${recipientEmail}.`
            );
        } catch (err) {
            setShareError(err.message || 'Unable to share this file.');
        } finally {
            setSharingFile(false);
        }
    }

    // Folder navigation
    function openFolder(folder) {
        setFolderHistory(previous => [...previous, currentFolder]);
        setCurrentFolder(folder);
        setMessage('');
        setError('');
    }

    function goBack() {
        if (folderHistory.length === 0) {
            setCurrentFolder(null);
            return;
        }

        const previousFolder = folderHistory[folderHistory.length - 1];

        setFolderHistory(previous => previous.slice(0, -1));
        setCurrentFolder(previousFolder);
        setMessage('');
        setError('');
    }

    function goToRoot() {
        setCurrentFolder(null);
        setFolderHistory([]);
        setMessage('');
        setError('');
    }

    // Format file size
    function formatSize(bytes) {
        if (!bytes) return '0 Bytes';

        const units = ['Bytes', 'KB', 'MB', 'GB', 'TB'];

        const index = Math.min(
            Math.floor(Math.log(bytes) / Math.log(1024)),
            units.length - 1
        );

        return `${(bytes / Math.pow(1024, index)).toFixed(2)} ${units[index]}`;
    }

    // Format upload date
    function formatDate(date) {
        if (!date) return '-';

        return new Date(date).toLocaleDateString('en-IN', {
            day: 'numeric',
            month: 'short',
            year: 'numeric'
        });
    }

    return (
        <div className="nv-layout my-files-layout">

            {/* COMMON SIDEBAR */}
            <aside className="nv-sidebar">

                <Link to="/user/dashboard" className="nv-logo">
                    <span className="nv-logo-icon">☁</span>
                    <span>NimbusVault</span>
                </Link>

                <nav className="nv-nav">

                    <p className="nv-nav-label">WORKSPACE</p>

                    <NavLink
                        to="/user/dashboard"
                        className={({ isActive }) =>
                            isActive ? 'nv-nav-link active' : 'nv-nav-link'
                        }
                    >
                        <span className="nv-nav-icon">▦</span>
                        <span>Dashboard</span>
                    </NavLink>

                    <NavLink
                        to="/user/files"
                        className={({ isActive }) =>
                            isActive ? 'nv-nav-link active' : 'nv-nav-link'
                        }
                    >
                        <span className="nv-nav-icon">📁</span>
                        <span>My Files</span>
                    </NavLink>

                    <NavLink
                        to="/user/shared-with-me"
                        className={({ isActive }) =>
                            isActive ? 'nv-nav-link active' : 'nv-nav-link'
                        }
                    >
                        <span className="nv-nav-icon">🤝</span>
                        <span>Shared Files</span>
                    </NavLink>

                    {/* TRASH */}
<NavLink
    to="/user/trash"
    className={({ isActive }) =>
        `nv-nav-link ${isActive ? 'active' : ''}`
    }
>
    <span className="nv-nav-icon">🗑️</span>
    <span>Trash</span>
</NavLink>

                </nav>

                <div className="nv-sidebar-footer">
                    <p>Secure cloud storage</p>
                    <small>© {new Date().getFullYear()} NimbusVault</small>
                </div>

            </aside>

            {/* MAIN CONTENT */}
            <main className="nv-main">

                {/* TOPBAR - SEARCH ONLY */}
                <header className="nv-topbar">

                    <div className="my-files-search">
                        <span>⌕</span>

                        <input
                            type="search"
                            placeholder="Search files and folders"
                            value={searchTerm}
                            onChange={event => setSearchTerm(event.target.value)}
                        />

                    </div>

                </header>

                {/* MY FILES CONTENT */}
                <div className="nv-page-content">

                    {/* PAGE HEADING */}
                    <div className="my-files-heading">

                        <div>
                            <h1>My Files</h1>
                            <p>Manage your files and folders in NimbusVault.</p>
                        </div>

                        <div className="my-files-heading-actions">

                            <select
                                className="my-files-sort"
                                value={sortOrder}
                                onChange={event => setSortOrder(event.target.value)}
                                aria-label="Sort files"
                            >
                                <option value="newest">Newest first</option>
                                <option value="oldest">Oldest first</option>
                                <option value="name">Name</option>
                            </select>

                            <button
                                type="button"
                                className="my-files-create-btn"
                                onClick={openFolderModal}
                            >
                                + New folder
                            </button>

                            <label className="my-files-upload-btn">
                                {uploading ? 'Uploading...' : '↑ Upload file'}

                                <input
                                    type="file"
                                    onChange={uploadFile}
                                    disabled={uploading}
                                />
                            </label>

                        </div>

                    </div>

                    {/* BREADCRUMB */}
                    <div className="my-files-breadcrumb">
                        <button type="button" onClick={goToRoot}>
                            My Files
                        </button>

                        {currentFolder && (
                            <>
                                <span>/</span>
                                <strong>{currentFolder.folderName}</strong>
                            </>
                        )}
                    </div>

                    {currentFolder && (
                        <button
                            type="button"
                            className="my-files-back-folder"
                            onClick={goBack}
                        >
                            ← Back to previous folder
                        </button>
                    )}

                    {message && (
                        <p className="files-success" role="status">
                            {message}
                        </p>
                    )}

                    {!showFolderModal && !showShareModal && error && (
                        <p className="files-error" role="alert">
                            {error}
                        </p>
                    )}

                    {loading ? (
                        <div className="my-files-loading">
                            Loading your files...
                        </div>
                    ) : (
                        <>

                            {/* FOLDERS */}
                            <section className="my-files-folder-section">

                                <div className="my-files-section-heading">
                                    <h2>Folders</h2>
                                    <span>{filteredFolders.length} folders</span>
                                </div>

                                {filteredFolders.length === 0 ? (
                                    <p className="my-files-empty">
                                        No folders found.
                                    </p>
                                ) : (
                                    <div className="my-files-folder-grid">

                                        {filteredFolders.map(folder => (
                                            <button
                                                type="button"
                                                className="my-files-folder-card"
                                                key={folder.id}
                                                onClick={() => openFolder(folder)}
                                            >
                                                <span className="my-files-folder-icon">
                                                    📁
                                                </span>

                                                <span className="my-files-folder-name">
                                                    {folder.folderName}
                                                </span>

                                                <span className="my-files-folder-type">
                                                    Folder
                                                </span>
                                            </button>
                                        ))}

                                    </div>
                                )}

                            </section>

                            {/* FILES */}
                            <section className="my-files-table-section">

                                <div className="my-files-section-heading">
                                    <h2>Files</h2>
                                    <span>{filteredFiles.length} files</span>
                                </div>

                                {filteredFiles.length === 0 ? (
                                    <div className="my-files-empty-table">
                                        <span>📄</span>
                                        <p>No files found.</p>
                                    </div>
                                ) : (
                                    <div className="my-files-table-wrapper">

                                        <table className="my-files-table">

                                            <thead>
                                                <tr>
                                                    <th>Name</th>
                                                    <th>Size</th>
                                                    <th>Uploaded</th>
                                                    <th>Actions</th>
                                                </tr>
                                            </thead>

                                            <tbody>
                                                {filteredFiles.map(file => (
                                                    <tr key={file.id}>

                                                        <td className="my-files-name-cell">
                                                            <span className="my-files-document-icon">
                                                                📄
                                                            </span>

                                                            <span>{file.fileName}</span>
                                                        </td>

                                                        <td>{formatSize(file.size)}</td>

                                                        <td>{formatDate(file.createdAt)}</td>

                                                        <td>
                                                            <div className="my-files-row-actions">

                                                                <button
                                                                    type="button"
                                                                    className="my-files-download-btn"
                                                                    onClick={() => downloadFile(file)}
                                                                >
                                                                    Download
                                                                </button>

                                                                <button
                                                                    type="button"
                                                                    className="my-files-share-btn"
                                                                    onClick={() => openShareModal(file)}
                                                                >
                                                                    Share
                                                                </button>

                                                                <button
                                                                    type="button"
                                                                    className="my-files-rename-btn"
                                                                    onClick={() => renameFile(file)}
                                                                >
                                                                    Rename
                                                                </button>

                                                                <button
                                                                    type="button"
                                                                    className="my-files-delete-btn"
                                                                    onClick={() => deleteFile(file)}
                                                                >
                                                                    Delete
                                                                </button>

                                                            </div>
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

            </main>

            {/* CREATE FOLDER MODAL */}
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
                                onChange={event => setNewFolderName(event.target.value)}
                                maxLength={255}
                                autoFocus
                                required
                            />

                            {error && (
                                <p className="files-error">{error}</p>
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

            {/* SHARE FILE MODAL */}
            {showShareModal && selectedFile && (
                <div
                    className="folder-modal-overlay"
                    onClick={closeShareModal}
                >
                    <div
                        className="folder-modal share-modal"
                        onClick={event => event.stopPropagation()}
                    >
                        <h2>Share File</h2>

                        <p className="share-file-name">
                            Sharing: <strong>{selectedFile.fileName}</strong>
                        </p>

                        <label className="share-input-label">
                            Recipient Email
                        </label>

                        <div className="share-search-row">

                            <input
                                type="email"
                                placeholder="Enter registered user's email"
                                value={shareEmail}
                                onChange={event => {
                                    setShareEmail(event.target.value);
                                    setRecipient(null);
                                    setShareError('');
                                }}
                                disabled={searchingUser || sharingFile}
                            />

                            <button
                                type="button"
                                className="share-search-btn"
                                onClick={findRecipient}
                                disabled={searchingUser || sharingFile}
                            >
                                {searchingUser ? 'Searching...' : 'Find User'}
                            </button>

                        </div>

                        {recipient && (
                            <div className="share-recipient-card">

                                <span className="share-recipient-icon">👤</span>

                                <div>
                                    <strong>{recipient.name}</strong>
                                    <p>{recipient.email}</p>
                                </div>

                                <span className="share-verified">✓ Found</span>

                            </div>
                        )}

                        <label className="share-input-label">
                            Permission
                        </label>

                        <select
                            className="share-permission-select"
                            value={permission}
                            onChange={event => setPermission(event.target.value)}
                            disabled={sharingFile}
                        >
                            <option value="VIEW">View Only</option>
                            <option value="DOWNLOAD">View and Download</option>
                        </select>

                        <p className="share-permission-info">
                            {permission === 'VIEW'
                                ? 'The recipient can view the file but cannot download it.'
                                : 'The recipient can view and download the file.'}
                        </p>

                        {shareError && (
                            <p className="files-error" role="alert">
                                {shareError}
                            </p>
                        )}

                        <div className="folder-modal-actions">

                            <button
                                type="button"
                                className="folder-cancel-btn"
                                onClick={closeShareModal}
                                disabled={searchingUser || sharingFile}
                            >
                                Cancel
                            </button>

                            <button
                                type="button"
                                className="folder-create-btn"
                                onClick={shareFile}
                                disabled={!recipient || sharingFile}
                            >
                                {sharingFile ? 'Sharing...' : 'Share File'}
                            </button>

                        </div>

                    </div>
                </div>
            )}

        </div>
    );
}

export default MyFiles;
