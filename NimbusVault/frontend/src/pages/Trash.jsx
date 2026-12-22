
import { useCallback, useEffect, useState } from 'react';
import { Link, NavLink } from 'react-router-dom';
import apiRequest from '../services/api';
import '../DashboardLayout.css';
import './Trash.css';

function Trash() {
    const [files, setFiles] = useState([]);
    const [loading, setLoading] = useState(true);
    const [error, setError] = useState('');
    const [message, setMessage] = useState('');
    const [searchTerm, setSearchTerm] = useState('');
    const [processingId, setProcessingId] = useState(null);
    const [emptyingTrash, setEmptyingTrash] = useState(false);

    const loadTrash = useCallback(async () => {
        try {
            setLoading(true);
            setError('');

            const response = await apiRequest('/files/trash?page=0&size=100');

            setFiles(response.content || []);
        } catch (err) {
            setError(err.message || 'Unable to load trash files.');
        } finally {
            setLoading(false);
        }
    }, []);

    useEffect(() => {
        loadTrash();
    }, [loadTrash]);

    async function restoreFile(file) {
        try {
            setProcessingId(file.id);
            setError('');
            setMessage('');

            await apiRequest(`/files/${file.id}/restore`, {
                method: 'PUT'
            });

            setFiles(previous =>
                previous.filter(item => item.id !== file.id)
            );

            setMessage(`"${file.fileName}" restored successfully.`);
        } catch (err) {
            setError(err.message || 'Unable to restore file.');
        } finally {
            setProcessingId(null);
        }
    }

    async function permanentlyDeleteFile(file) {
        const confirmed = window.confirm(
            `Permanently delete "${file.fileName}"? This action cannot be undone.`
        );

        if (!confirmed) return;

        try {
            setProcessingId(file.id);
            setError('');
            setMessage('');

            await apiRequest(`/files/${file.id}/permanent`, {
                method: 'DELETE'
            });

            setFiles(previous =>
                previous.filter(item => item.id !== file.id)
            );

            setMessage(`"${file.fileName}" permanently deleted.`);
        } catch (err) {
            setError(err.message || 'Unable to permanently delete file.');
        } finally {
            setProcessingId(null);
        }
    }

    // EMPTY ENTIRE TRASH
    async function emptyTrash() {
        if (files.length === 0) return;

        const confirmed = window.confirm(
            `Are you sure you want to permanently delete all ${files.length} files in Trash?\n\nThis action cannot be undone.`
        );

        if (!confirmed) return;

        try {
            setEmptyingTrash(true);
            setError('');
            setMessage('');

            const results = await Promise.allSettled(
                files.map(file =>
                    apiRequest(`/files/${file.id}/permanent`, {
                        method: 'DELETE'
                    })
                )
            );

            const successfulIds = [];
            let failedCount = 0;

            results.forEach((result, index) => {
                if (result.status === 'fulfilled') {
                    successfulIds.push(files[index].id);
                } else {
                    failedCount++;
                }
            });

            setFiles(previous =>
                previous.filter(file => !successfulIds.includes(file.id))
            );

            if (failedCount === 0) {
                setMessage(
                    `Trash emptied successfully. ${successfulIds.length} files permanently deleted.`
                );
            } else {
                setMessage(
                    `${successfulIds.length} files permanently deleted.`
                );

                setError(
                    `${failedCount} file(s) could not be deleted. Please try again.`
                );
            }

        } catch (err) {
            setError(err.message || 'Unable to empty Trash.');
        } finally {
            setEmptyingTrash(false);
        }
    }

    function formatSize(bytes) {
        if (!bytes) return '0 Bytes';

        const units = ['Bytes', 'KB', 'MB', 'GB', 'TB'];

        const index = Math.min(
            Math.floor(Math.log(bytes) / Math.log(1024)),
            units.length - 1
        );

        return `${(bytes / Math.pow(1024, index)).toFixed(2)} ${units[index]}`;
    }

    function formatDate(date) {
        if (!date) return '-';

        const parsedDate = new Date(date);

        if (Number.isNaN(parsedDate.getTime())) {
            return '-';
        }

        return parsedDate.toLocaleDateString('en-IN', {
            day: 'numeric',
            month: 'short',
            year: 'numeric'
        });
    }

    const filteredFiles = files.filter(file =>
        file.fileName?.toLowerCase().includes(searchTerm.toLowerCase())
    );

    return (
        <div className="nv-layout trash-layout">

            {/* SIDEBAR */}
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
                        <span>Shared With Me</span>
                    </NavLink>

                    <NavLink
                        to="/user/trash"
                        className={({ isActive }) =>
                            isActive ? 'nv-nav-link active' : 'nv-nav-link'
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

                {/* TOPBAR */}
                <header className="nv-topbar">

                    <div className="trash-search">
                        <span>⌕</span>

                        <input
                            type="search"
                            placeholder="Search deleted files"
                            value={searchTerm}
                            onChange={event => setSearchTerm(event.target.value)}
                        />

                    </div>

                </header>

                {/* PAGE CONTENT */}
                <div className="nv-page-content">

                    {/* PAGE HEADING */}
                    <div className="trash-heading">

                        <div>
                            <h1>Trash</h1>

                            <p>
                                Manage your deleted files. Restore them or delete them permanently.
                            </p>
                        </div>

                        {/* EMPTY TRASH BUTTON */}
                        <button
                            type="button"
                            className="trash-empty-btn"
                            onClick={emptyTrash}
                            disabled={
                                loading ||
                                emptyingTrash ||
                                files.length === 0 ||
                                processingId !== null
                            }
                        >
                            {emptyingTrash
                                ? 'Emptying Trash...'
                                : '🗑️ Empty Trash'}
                        </button>

                    </div>

                    {/* INFORMATION */}
                    <div className="trash-info">

                        <span>ℹ️</span>

                        <p>
                            Items in Trash are deleted forever after 30 days.
                            You can also empty Trash manually at any time.
                            Permanent deletion cannot be undone.
                        </p>

                    </div>

                    {/* SUCCESS MESSAGE */}
                    {message && (
                        <p className="trash-success" role="status">
                            {message}
                        </p>
                    )}

                    {/* ERROR MESSAGE */}
                    {error && (
                        <p className="trash-error" role="alert">
                            {error}
                        </p>
                    )}

                    {/* DELETED FILES */}
                    <section className="trash-table-section">

                        <div className="trash-section-heading">

                            <h2>Deleted files</h2>

                            <span>
                                {filteredFiles.length} files
                            </span>

                        </div>

                        {loading ? (

                            <div className="trash-empty">
                                Loading deleted files...
                            </div>

                        ) : filteredFiles.length === 0 ? (

                            <div className="trash-empty">

                                <span>🗑️</span>

                                <h3>
                                    {searchTerm
                                        ? 'No matching files'
                                        : 'Trash is empty'}
                                </h3>

                                <p>
                                    {searchTerm
                                        ? 'Try another file name.'
                                        : 'Deleted files will appear here.'}
                                </p>

                            </div>

                        ) : (

                            <div className="trash-table-wrapper">

                                <table className="trash-table">

                                    <thead>
                                        <tr>
                                            <th>File name</th>
                                            <th>Size</th>
                                            <th>Deleted date</th>
                                            <th>Actions</th>
                                        </tr>
                                    </thead>

                                    <tbody>

                                        {filteredFiles.map(file => (

                                            <tr key={file.id}>

                                                <td className="trash-file-name">
                                                    <span>📄</span>
                                                    <span>{file.fileName}</span>
                                                </td>

                                                <td>
                                                    {formatSize(file.size)}
                                                </td>

                                                <td>
                                                    {formatDate(
                                                        file.deletedAt || file.createdAt
                                                    )}
                                                </td>

                                                <td>

                                                    <div className="trash-actions">

                                                        <button
                                                            type="button"
                                                            className="trash-restore-btn"
                                                            onClick={() => restoreFile(file)}
                                                            disabled={
                                                                processingId !== null ||
                                                                emptyingTrash
                                                            }
                                                        >
                                                            {processingId === file.id
                                                                ? 'Processing...'
                                                                : 'Restore'}
                                                        </button>

                                                        <button
                                                            type="button"
                                                            className="trash-delete-btn"
                                                            onClick={() => permanentlyDeleteFile(file)}
                                                            disabled={
                                                                processingId !== null ||
                                                                emptyingTrash
                                                            }
                                                        >
                                                            Delete permanently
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

                </div>

            </main>

        </div>
    );
}

export default Trash;
