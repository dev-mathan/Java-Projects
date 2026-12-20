
import { useCallback, useEffect, useRef, useState } from 'react';
import { Link, useSearchParams } from 'react-router-dom';
import apiRequest from '../services/api';
import './SharedWithMe.css';

function SharedWithMe() {

    const [searchParams] = useSearchParams();

    const [sharedFiles, setSharedFiles] = useState([]);
    const [isLoading, setIsLoading] = useState(true);
    const [error, setError] = useState('');
    const [activeAction, setActiveAction] = useState(null);

    // Prevent the same email action from executing more than once.
    const processedEmailAction = useRef(null);

    const shareId = searchParams.get('shareId');
    const emailAction = searchParams.get('action');

    // FETCH SHARED FILES
    const fetchSharedFiles = useCallback(async () => {

        try {

            setIsLoading(true);
            setError('');

            const data = await apiRequest('/shares/with-me');

            const files = Array.isArray(data) ? data : [];

            setSharedFiles(files);

            return files;

        } catch (err) {

            setError(err.message || 'Unable to load shared files.');

            return null;

        } finally {

            setIsLoading(false);

        }

    }, []);

    // LOAD SHARED FILES WHEN PAGE OPENS
    useEffect(() => {

        fetchSharedFiles();

    }, [fetchSharedFiles]);

    // FORMAT DATE
    function formatDate(date) {

        if (!date) return 'Unknown date';

        return new Date(date).toLocaleString();

    }

    // VIEW SHARED FILE
    async function handleView(file, openInNewTab = true) {

        let previewWindow = null;

        // Open the tab immediately for manual clicks.
        // Automatic email actions use the current tab.
        if (openInNewTab) {

            previewWindow = window.open('', '_blank');

            if (!previewWindow) {

                setError('Please allow pop-ups to preview shared files.');

                return;

            }
        }

        try {

            setActiveAction(`${file.id}-view`);
            setError('');

            const response = await apiRequest(
                `/shares/${file.id}/view`
            );

            const blob = await response.blob();

            const fileUrl = URL.createObjectURL(blob);

            if (openInNewTab) {

                previewWindow.location.href = fileUrl;

            } else {

                // Open the authorized file in the current tab.
                window.location.assign(fileUrl);

            }

            // Release the temporary browser URL later.
            window.setTimeout(() => {

                URL.revokeObjectURL(fileUrl);

            }, 60000);

        } catch (err) {

            if (previewWindow) {
                previewWindow.close();
            }

            setError(err.message || 'Unable to preview this file.');

        } finally {

            setActiveAction(null);

        }

    }

    // DOWNLOAD SHARED FILE
    async function handleDownload(file) {

        try {

            setActiveAction(`${file.id}-download`);
            setError('');

            const response = await apiRequest(
                `/shares/${file.id}/download`
            );

            const blob = await response.blob();

            const fileUrl = URL.createObjectURL(blob);

            const link = document.createElement('a');

            link.href = fileUrl;
            link.download = file.fileName || 'shared-file';

            document.body.appendChild(link);

            link.click();

            link.remove();

            // Allow the browser time to start the download.
            window.setTimeout(() => {

                URL.revokeObjectURL(fileUrl);

            }, 60000);

        } catch (err) {

            setError(err.message || 'Unable to download this file.');

        } finally {

            setActiveAction(null);

        }

    }

    // AUTOMATICALLY PROCESS EMAIL LINKS
    useEffect(() => {

        // Wait until shared files have finished loading.
        if (isLoading || error) {
            return;
        }

        // No email action requested.
        if (!shareId && !emailAction) {
            return;
        }

        if (!shareId || !emailAction) {

            setError('Invalid shared-file link.');

            return;

        }

        const actionKey = `${shareId}:${emailAction}`;

        // Avoid processing the same email link repeatedly.
        if (processedEmailAction.current === actionKey) {
            return;
        }

        processedEmailAction.current = actionKey;

        // Find the requested shared file.
        const file = sharedFiles.find(
            item => String(item.id) === String(shareId)
        );

        if (!file) {

            setError(
                'This file was not shared with your account or is no longer available.'
            );

            return;

        }

        // Check whether the requested action is valid.
        if (emailAction === 'view') {

            if (file.permission !== 'VIEW') {

                setError(
                    'You do not have permission to view this file.'
                );

                return;

            }

            // Automatically open the file in the current tab.
            handleView(file, false);

        } else if (emailAction === 'download') {

            if (file.permission !== 'DOWNLOAD') {

                setError(
                    'You do not have permission to download this file.'
                );

                return;

            }

            // Automatically download the file.
            handleDownload(file);

        } else {

            setError('Invalid file action.');

        }

    }, [shareId, emailAction, sharedFiles, isLoading, error]);

    return (

        <div className="shared-files-page">

            <aside className="shared-files-sidebar">

                <div className="shared-files-logo">
                    <span>☁</span>
                    NimbusVault
                </div>

                <nav className="shared-files-nav">

                    <Link to="/user/dashboard">
                        <span>▦</span> Dashboard
                    </Link>

                    <Link to="/user/files">
                        <span>📁</span> My Files
                    </Link>

                    <Link
                        to="/user/shared-with-me"
                        className="active"
                    >
                        <span>🤝</span> Shared With Me
                    </Link>

                </nav>

                <div className="shared-files-sidebar-footer">
                    <p>Secure Cloud Storage</p>
                    <small>© 2026 NimbusVault</small>
                </div>

            </aside>

            <main className="shared-files-main">

                <header className="shared-files-header">

                    <div>
                        <h1>Shared With Me</h1>

                        <p>
                            Access files shared with you by other
                            NimbusVault users.
                        </p>
                    </div>

                    <Link
                        to="/user/dashboard"
                        className="shared-back-button"
                    >
                        ← Dashboard
                    </Link>

                </header>

                <section className="shared-files-content">

                    <div className="shared-files-title">

                        <div>
                            <h2>Received Files</h2>

                            <p>
                                Files and permissions granted to you.
                            </p>
                        </div>

                        <button
                            className="shared-refresh-button"
                            onClick={fetchSharedFiles}
                            disabled={isLoading}
                        >
                            ↻ Refresh
                        </button>

                    </div>

                    {isLoading && (

                        <div className="shared-message">
                            Loading shared files...
                        </div>

                    )}

                    {error && (

                        <div className="shared-error" role="alert">
                            {error}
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

                            {sharedFiles.map((file) => (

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
                                            Shared by: {file.ownerName}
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

                                        {file.permission === 'VIEW' && (

                                            <button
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
