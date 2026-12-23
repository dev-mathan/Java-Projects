
import { useEffect, useState } from 'react';
import { NavLink, Link } from 'react-router-dom';
import apiRequest, { logout } from '../services/api';
import '../DashboardLayout.css';
import './UserDashboard.css';

function UserDashboard() {
    const [storage, setStorage] = useState(null);
    const [isLoading, setIsLoading] = useState(true);
    const [error, setError] = useState('');

    // Get logged-in user details from the current tab
    const storedUser = (() => {
        try {
            return JSON.parse(sessionStorage.getItem('user') || '{}');
        } catch {
            return {};
        }
    })();

    const displayName =
        storedUser.name ||
        storedUser.fullName ||
        storedUser.username ||
        'My Account';

    const displayInitial = displayName.charAt(0).toUpperCase();

    useEffect(() => {
        async function fetchStorageUsage() {
            try {
                setIsLoading(true);
                setError('');

                const data = await apiRequest('/files/storage');
                setStorage(data);
            } catch (error) {
                setError(
                    error.message || 'Unable to load storage information.'
                );
            } finally {
                setIsLoading(false);
            }
        }

        fetchStorageUsage();
    }, []);

    function formatStorage(bytes) {
        if (bytes === null || bytes === undefined || bytes === 0) {
            return '0 Bytes';
        }

        const units = ['Bytes', 'KB', 'MB', 'GB', 'TB'];

        const index = Math.min(
            Math.floor(Math.log(bytes) / Math.log(1024)),
            units.length - 1
        );

        return `${(bytes / Math.pow(1024, index)).toFixed(2)} ${units[index]}`;
    }

    const usage = Math.min(
        Math.max(Number(storage?.usagePercentage) || 0, 0),
        100
    );

    return (
        <div className="nv-layout user-dashboard">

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

                {/* STORAGE INFORMATION */}
                <div className="nv-sidebar-extra">

                    <div className="sidebar-storage">

                        <div className="sidebar-storage-heading">
                            <span>Storage</span>
                            <span>{usage.toFixed(1)}%</span>
                        </div>

                        <div className="sidebar-storage-track">
                            <div
                                className="sidebar-storage-fill"
                                style={{ width: `${usage}%` }}
                            />
                        </div>

                        {storage && (
                            <p>
                                {formatStorage(storage.storageUsed)} of{' '}
                                {formatStorage(storage.storageLimit)} used
                            </p>
                        )}

                    </div>

                </div>

                {/* SIDEBAR FOOTER */}
                <div className="nv-sidebar-footer">
                    <p>Secure Cloud Storage</p>
                    <small>© 2026 NimbusVault</small>
                </div>

            </aside>

            {/* MAIN CONTENT */}
            <main className="nv-main">

                {/* TOPBAR */}
                <header className="nv-topbar">

                    <div className="nv-topbar-heading">
                        <h2>Dashboard</h2>
                        <p>Manage your cloud storage</p>
                    </div>

                    {/* ACCOUNT DETAILS AND LOGOUT */}
                    <div className="dashboard-account">

                        <div className="dashboard-account-info">
                            <span className="dashboard-avatar">
                                {displayInitial}
                            </span>

                            <span className="dashboard-account-name">
                                {displayName}
                            </span>
                        </div>

                        <button
                            type="button"
                            className="dashboard-logout-button"
                            onClick={logout}
                        >
                            Sign Out
                        </button>

                    </div>

                </header>

                {/* DASHBOARD CONTENT */}
                <div className="nv-page-content dashboard-body">

                    {/* WELCOME BANNER */}
                    <section className="dashboard-welcome">

                        <div className="welcome-content">

                            <span className="welcome-label">
                                YOUR PERSONAL CLOUD STORAGE
                            </span>

                            <h1>Welcome to NimbusVault 👋</h1>

                            <p>
                                Your files, securely stored.
                                Access them anytime, anywhere.
                            </p>

                            <Link
                                to="/user/files"
                                className="welcome-button"
                            >
                                Explore My Files
                                <span>→</span>
                            </Link>

                        </div>

                        <div className="welcome-icon">
                            ☁
                        </div>

                    </section>

                    {/* STORAGE OVERVIEW */}
                    <section className="dashboard-content">

                        <div className="section-heading">
                            <div>
                                <h2>Storage Overview</h2>
                                <p>Monitor your cloud storage usage</p>
                            </div>
                        </div>

                        {isLoading && (
                            <div className="dashboard-message">
                                Loading storage information...
                            </div>
                        )}

                        {error && (
                            <div className="dashboard-error" role="alert">
                                {error}
                            </div>
                        )}

                        {storage && !isLoading && (
                            <div className="storage-card">

                                <div className="storage-card-header">

                                    <div className="storage-title">
                                        <span className="storage-icon">
                                            ☁
                                        </span>

                                        <div>
                                            <h3>Cloud Storage</h3>
                                            <p>Your storage usage</p>
                                        </div>
                                    </div>

                                    <span className="storage-badge">
                                        <span className="active-dot" />
                                        Active
                                    </span>

                                </div>

                                <div className="storage-percentage">
                                    {usage.toFixed(1)}%
                                </div>

                                <p className="storage-description">
                                    of your storage space is currently used
                                </p>

                                <div
                                    className="storage-progress"
                                    role="progressbar"
                                    aria-label="Storage usage"
                                    aria-valuenow={usage}
                                    aria-valuemin="0"
                                    aria-valuemax="100"
                                >
                                    <div
                                        className="storage-progress-fill"
                                        style={{ width: `${usage}%` }}
                                    />
                                </div>

                                <div className="storage-details">

                                    <div className="storage-detail-item">
                                        <div className="detail-label">
                                            <span className="detail-dot used-dot" />
                                            <p>Used</p>
                                        </div>

                                        <strong>
                                            {formatStorage(storage.storageUsed)}
                                        </strong>
                                    </div>

                                    <div className="storage-detail-item">
                                        <div className="detail-label">
                                            <span className="detail-dot total-dot" />
                                            <p>Total Storage</p>
                                        </div>

                                        <strong>
                                            {formatStorage(storage.storageLimit)}
                                        </strong>
                                    </div>

                                    <div className="storage-detail-item">
                                        <div className="detail-label">
                                            <span className="detail-dot remaining-dot" />
                                            <p>Available</p>
                                        </div>

                                        <strong>
                                            {formatStorage(storage.remainingStorage)}
                                        </strong>
                                    </div>

                                </div>

                            </div>
                        )}

                    </section>

                    {/* QUICK ACCESS */}
                    <section className="dashboard-quick-actions">

                        <div className="section-heading">
                            <div>
                                <h2>Quick Access</h2>
                                <p>
                                    Quickly access your files and shared documents
                                </p>
                            </div>
                        </div>

                        <div className="quick-access-grid">

                            <Link
                                to="/user/files"
                                className="quick-action-card"
                            >
                                <span className="quick-action-icon files-icon">
                                    📁
                                </span>

                                <div className="quick-action-info">
                                    <h3>My Files</h3>
                                    <p>
                                        View and manage your files and folders
                                    </p>
                                </div>

                                <span className="quick-arrow">→</span>
                            </Link>

                            <Link
                                to="/user/shared-with-me"
                                className="quick-action-card"
                            >
                                <span className="quick-action-icon shared-icon">
                                    🤝
                                </span>

                                <div className="quick-action-info">
                                    <h3>Shared With Me</h3>
                                    <p>
                                        Access files shared by other users
                                    </p>
                                </div>

                                <span className="quick-arrow">→</span>
                            </Link>

                        </div>

                    </section>

                </div>

            </main>

        </div>
    );
}

export default UserDashboard;
