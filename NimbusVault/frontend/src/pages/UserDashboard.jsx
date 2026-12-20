
import { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import apiRequest from '../services/api';
import './UserDashboard.css';

function UserDashboard() {
    const [storage, setStorage] = useState(null);
    const [isLoading, setIsLoading] = useState(true);
    const [error, setError] = useState('');

    useEffect(() => {
        async function fetchStorageUsage() {
            try {
                setIsLoading(true);
                setError('');

                const data = await apiRequest('/files/storage');
                setStorage(data);
            } catch (error) {
                setError(error.message);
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
        <div className="user-dashboard">

            <aside className="dashboard-sidebar">
                <div className="dashboard-logo">
                    <span className="logo-icon">☁</span>
                    <span>NimbusVault</span>
                </div>

                <nav className="dashboard-nav">
                    <Link to="/user/dashboard" className="nav-item active">
                        <span>▦</span> Dashboard
                    </Link>

                    <Link to="/user/files" className="nav-item">
                        <span>📁</span> My Files
                    </Link>
                    <Link to="/user/shared-with-me" className="nav-item">
    <span>🤝</span> Shared With Me
</Link>
                </nav>

                <div className="sidebar-footer">
                    <p>Secure Cloud Storage</p>
                    <small>© 2026 NimbusVault</small>
                </div>
            </aside>

            <main className="dashboard-main">

                <header className="dashboard-topbar">
                    <div>
                        <h2>Dashboard</h2>
                        <p>Manage your cloud storage</p>
                    </div>

                    <Link to="/user/files" className="topbar-button">
                        + Upload Files
                    </Link>
                </header>

                <section className="dashboard-welcome">
                    <div>
                        <h1>Welcome to NimbusVault 👋</h1>
                        <p>
                            Your files, securely stored.
                            Access them anytime, anywhere.
                        </p>
                    </div>

                    <div className="welcome-icon">☁️</div>
                </section>

                <section className="dashboard-content">

                    <div className="section-heading">
                        <h2>Storage Overview</h2>
                        <p>Monitor your cloud storage usage</p>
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
                        <>
                            <div className="storage-card">

                                <div className="storage-card-header">
                                    <div>
                                        <span className="storage-icon">☁️</span>
                                        <h3>Cloud Storage</h3>
                                    </div>

                                    <span className="storage-badge">
                                        Active
                                    </span>
                                </div>

                                <div className="storage-percentage">
                                    {usage.toFixed(1)}%
                                </div>

                                <p className="storage-description">
                                    of your storage space is currently used
                                </p>

                                <div className="storage-progress">
                                    <div
                                        className="storage-progress-fill"
                                        style={{ width: `${usage}%` }}
                                    />
                                </div>

                                <div className="storage-details">
                                    <div>
                                        <span className="detail-dot used-dot" />
                                        <p>Used</p>
                                        <strong>
                                            {formatStorage(storage.storageUsed)}
                                        </strong>
                                    </div>

                                    <div>
                                        <span className="detail-dot total-dot" />
                                        <p>Total Storage</p>
                                        <strong>
                                            {formatStorage(storage.storageLimit)}
                                        </strong>
                                    </div>

                                    <div>
                                        <span className="detail-dot remaining-dot" />
                                        <p>Available</p>
                                        <strong>
                                            {formatStorage(storage.remainingStorage)}
                                        </strong>
                                    </div>
                                </div>
                            </div>

                            <div className="dashboard-quick-actions">
                                <div>
                                    <h2>Quick Access</h2>
                                    <p>Manage your documents and folders</p>
                                </div>

                                <Link to="/user/files" className="quick-action-card">
                                    <span className="quick-action-icon">📁</span>
                                    <div>
                                        <h3>My Files</h3>
                                        <p>View and manage your files</p>
                                    </div>
                                    <span className="quick-arrow">→</span>
                                </Link>
                            </div>
                        </>
                    )}

                </section>

            </main>
        </div>
    );
}

export default UserDashboard;
