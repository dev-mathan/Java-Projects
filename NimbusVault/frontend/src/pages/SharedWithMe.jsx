
import { useCallback, useEffect, useRef, useState } from 'react';
import { Link, NavLink, useSearchParams } from 'react-router-dom';
import apiRequest from '../services/api';
import '../DashboardLayout.css';
import './SharedWithMe.css';

function SharedWithMe() {
    const [sharedFiles, setSharedFiles] = useState([]);
    const [isLoading, setIsLoading] = useState(true);
    const [error, setError] = useState('');
    const [activeAction, setActiveAction] = useState(null);

    const [searchParams] = useSearchParams();
    const processedEmailAction = useRef(null);

    const shareId = searchParams.get('shareId');
    const emailAction = searchParams.get('action');

    const fetchSharedFiles = useCallback(async () => {
        try {
            setIsLoading(true);
            setError('');

            const data = await apiRequest('/shares/with-me');
            setSharedFiles(Array.isArray(data) ? data : []);
        } catch (err) {
            setError(err.message || 'Unable to load shared files.');
        } finally {
            setIsLoading(false);
        }
    }, []);

    useEffect(() => {
        fetchSharedFiles();
    }, [fetchSharedFiles]);

    function formatDate(date) {
        if (!date) return 'Unknown date';

        const parsedDate = new Date(date);

        if (Number.isNaN(parsedDate.getTime())) {
            return 'Unknown date';
        }

        return parsedDate.toLocaleString();
    }

    async function handleView(file, fromEmail = false) {
        let previewWindow = null;

        if (!fromEmail) {
            previewWindow = window.open('', '_blank');

            if (!previewWindow) {
                setError('Please allow pop-ups to preview shared files.');
                return;
            }

            previewWindow.document.title = 'Opening shared file...';
            previewWindow.document.body.innerHTML =
                '<p style="font-family:Arial;padding:20px">Opening your file...</p>';
        }

        try {
            setActiveAction(`${file.id}-view`);
            setError('');

            const response = await apiRequest(`/shares/${file.id}/view`);
            const blob = await response.blob();
            const fileUrl = window.URL.createObjectURL(blob);

            if (fromEmail) {
                window.location.assign(fileUrl);
            } else if (previewWindow && !previewWindow.closed) {
                previewWindow.location.href = fileUrl;
            } else {
                window.URL.revokeObjectURL(fileUrl);
                throw new Error('Unable to open the preview window.');
            }
        } catch (err) {
            if (previewWindow && !previewWindow.closed) {
                previewWindow.close();
            }

            setError(err.message || 'Unable to preview this file.');
        } finally {
            setActiveAction(null);
        }
    }

    async function handleDownload(file) {
        try {
            setActiveAction(`${file.id}-download`);
            setError('');

            const response = await apiRequest(`/shares/${file.id}/download`);
            const blob = await response.blob();
            const fileUrl = window.URL.createObjectURL(blob);

            const link = document.createElement('a');
            link.href = fileUrl;
            link.download = file.fileName || 'shared-file';

            document.body.appendChild(link);
            link.click();
            link.remove();

            window.setTimeout(() => {
                window.URL.revokeObjectURL(fileUrl);
            }, 60000);
        } catch (err) {
            setError(err.message || 'Unable to download this file.');
        } finally {
            setActiveAction(null);
        }
    }

    useEffect(() => {
        if (isLoading || !shareId || !emailAction) {
            return;
        }

        const actionKey = `${shareId}-${emailAction}`;

        if (processedEmailAction.current === actionKey) {
            return;
        }

        processedEmailAction.current = actionKey;

        async function processEmailAction() {
            if (emailAction !== 'view' && emailAction !== 'download') {
                setError('Invalid file-sharing link.');
                return;
            }

            const file = sharedFiles.find(
                item => String(item.id) === String(shareId)
            );

            if (!file) {
                setError(
                    'This shared file was not found in your account. ' +
                    'It may have been revoked or shared with another user.'
                );
                return;
            }

            if (
                emailAction === 'view' &&
                !['VIEW', 'DOWNLOAD'].includes(file.permission)
            ) {
                setError('You do not have permission to view this file.');
                return;
            }

            if (
                emailAction === 'download' &&
                file.permission !== 'DOWNLOAD'
            ) {
                setError('You do not have permission to download this file.');
                return;
            }

            if (emailAction === 'view') {
                await handleView(file, true);
            } else {
                await handleDownload(file);
            }
        }

        processEmailAction();
    }, [isLoading, shareId, emailAction, sharedFiles]);

    return (
        <div className="nv-layout shared-files-page">

            {/* SIDEBAR */}
            <aside className="nv-sidebar">

                <Link to="/user/dashboard" className="nv-logo">
                    <span className="nv-logo-icon">☁</span>
                    NimbusVault
                </Link>

                <nav className="nv-nav">

                    <span className="nv-nav-label">MENU</span>

                    {/* DASHBOARD */}
                    <NavLink
                        to="/user/dashboard"
                        className={({ isActive }) =>
                            `nv-nav-link ${isActive ? 'active' : ''}`
                        }
                    >
                        <span className="nv-nav-icon">▦</span>
                        Dashboard
                    </NavLink>

                    {/* MY FILES */}
                    <NavLink
                        to="/user/files"
                        className={({ isActive }) =>
                            `nv-nav-link ${isActive ? 'active' : ''}`
                        }
                    >
                        <span className="nv-nav-icon">📁</span>
                        My Files
                    </NavLink>

                    {/* SHARED WITH ME */}
                    <NavLink
                        to="/user/shared-with-me"
                        className={({ isActive }) =>
                            `nv-nav-link ${isActive ? 'active' : ''}`
                        }
                    >
                        <span className="nv-nav-icon">🤝</span>
                        Shared Files
                    </NavLink>

                    {/* TRASH - SEPARATE BUTTON */}
                    <NavLink
                        to="/user/trash"
                        className={({ isActive }) =>
                            `nv-nav-link ${isActive ? 'active' : ''}`
                        }
                    >
                        <span className="nv-nav-icon">🗑️</span>
                        Trash
                    </NavLink>

                </nav>

                <div className="nv-sidebar-footer">
                    <p>Secure Cloud Storage</p>
                    <small>© 2026 NimbusVault</small>
                </div>

            </aside>

            {/* MAIN CONTENT */}
            <main className="nv-main">

                {/* COMMON TOPBAR */}
                <header className="nv-topbar">

                    <div className="nv-topbar-heading">
                        <h1>Shared With Me</h1>
                        <p>
                            Access files shared with you by other NimbusVault users.
                        </p>
                    </div>

                    <Link
                        to="/user/dashboard"
                        className="nv-topbar-action shared-back-button"
                    >
                        ← Dashboard
                    </Link>

                </header>

                {/* PAGE CONTENT */}
                <section className="nv-page-content shared-files-content">

                    <div className="shared-files-title">

                        <div>
                            <h2>Received Files</h2>
                            <p>Files and permissions granted to you.</p>
                        </div>

                        <button
                            type="button"
                            className="shared-refresh-button"
                            onClick={fetchSharedFiles}
                            disabled={isLoading}
                        >
                            {isLoading ? 'Refreshing...' : '↻ Refresh'}
                        </button>

                    </div>

                    {error && (
                        <div className="shared-error" role="alert">
                            {error}
                        </div>
                    )}

                    {isLoading && (
                        <div className="shared-message">
                            Loading shared files...
                        </div>
                    )}

                    {!isLoading && !error && sharedFiles.length === 0 && (
                        <div className="shared-empty">
                            <div>📂</div>
                            <h3>No shared files yet</h3>
                            <p>
                                Files shared with you will appear here.
                            </p>
                        </div>
                    )}

                    {!isLoading && sharedFiles.length > 0 && (
                        <div className="shared-files-list">

                            {sharedFiles.map(file => (
                                <article
                                    className="shared-file-card"
                                    key={file.id}
                                >

                                    <div className="shared-file-icon">
                                        📄
                                    </div>

                                    <div className="shared-file-details">
                                        <h3>{file.fileName}</h3>

                                        <p>
                                            Shared by: {file.ownerName || 'Unknown user'}
                                        </p>

                                        <small>
                                            Received: {formatDate(file.createdAt)}
                                        </small>
                                    </div>

                                    <div className="shared-file-actions">

                                        <span
                                            className={`permission-badge ${
                                                file.permission === 'VIEW'
                                                    ? 'view-permission'
                                                    : 'download-permission'
                                            }`}
                                        >
                                            {file.permission}
                                        </span>

                                        {['VIEW', 'DOWNLOAD'].includes(file.permission) && (
                                            <button
                                                type="button"
                                                className="shared-view-button"
                                                onClick={() => handleView(file)}
                                                disabled={activeAction !== null}
                                            >
                                                {activeAction === `${file.id}-view`
                                                    ? 'Opening...'
                                                    : 'View'}
                                            </button>
                                        )}

                                        {file.permission === 'DOWNLOAD' && (
                                            <button
                                                type="button"
                                                className="shared-download-button"
                                                onClick={() => handleDownload(file)}
                                                disabled={activeAction !== null}
                                            >
                                                {activeAction === `${file.id}-download`
                                                    ? 'Downloading...'
                                                    : 'Download'}
                                            </button>
                                        )}

                                    </div>

                                </article>
                            ))}

                        </div>
                    )}

                </section>

            </main>

        </div>
    );
}

export default SharedWithMe;
