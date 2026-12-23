
import { useCallback, useEffect, useMemo, useState } from 'react';
import { Link, NavLink } from 'react-router-dom';
import apiRequest, { logout } from '../services/api';
import './AdminDashboard.css';
import './AdminStorage.css';

function AdminStorage() {
    const [users, setUsers] = useState([]);
    const [search, setSearch] = useState('');
    const [loading, setLoading] = useState(true);
    const [error, setError] = useState('');

    const storedUser = (() => {
        try {
            return JSON.parse(sessionStorage.getItem('user') || '{}');
        } catch {
            return {};
        }
    })();

    const adminName =
        storedUser.name ||
        storedUser.fullName ||
        storedUser.username ||
        'Admin';

    const adminInitial = adminName.charAt(0).toUpperCase();

    const loadUsers = useCallback(async () => {
        try {
            setLoading(true);
            setError('');

            const data = await apiRequest('/admin/users');

            setUsers(Array.isArray(data) ? data : []);
        } catch (err) {
            setError(err.message || 'Unable to load storage information.');
        } finally {
            setLoading(false);
        }
    }, []);

    useEffect(() => {
        loadUsers();
    }, [loadUsers]);

    // Only regular users are included in storage statistics.
    const regularUsers = useMemo(
        () => users.filter(user => user.role !== 'ADMIN'),
        [users]
    );

    const storageStats = useMemo(() => {
        return regularUsers.reduce(
            (totals, user) => {
                totals.used += Number(user.storageUsed) || 0;
                totals.allocated += Number(user.storageLimit) || 0;
                return totals;
            },
            { used: 0, allocated: 0 }
        );
    }, [regularUsers]);

    const remainingStorage = Math.max(
        storageStats.allocated - storageStats.used,
        0
    );

    const overallPercentage =
        storageStats.allocated > 0
            ? Math.min(
                (storageStats.used / storageStats.allocated) * 100,
                100
            )
            : 0;

    function formatStorage(bytes) {
        const value = Number(bytes) || 0;

        if (value < 1024) {
            return `${value} B`;
        }

        const units = ['KB', 'MB', 'GB', 'TB'];
        let size = value / 1024;
        let unitIndex = 0;

        while (size >= 1024 && unitIndex < units.length - 1) {
            size /= 1024;
            unitIndex++;
        }

        return `${size.toFixed(2)} ${units[unitIndex]}`;
    }

    function getUsagePercentage(user) {
        const used = Number(user.storageUsed) || 0;
        const limit = Number(user.storageLimit) || 0;

        if (limit <= 0) return 0;

        return Math.min((used / limit) * 100, 100);
    }

    function getUsageClass(percentage) {
        if (percentage >= 90) return 'critical';
        if (percentage >= 75) return 'warning';
        return 'normal';
    }

    const filteredUsers = regularUsers.filter(user => {
        const searchText = search.toLowerCase();

        return (
            (user.name || '').toLowerCase().includes(searchText) ||
            (user.email || '').toLowerCase().includes(searchText)
        );
    });

    const usersNearLimit = regularUsers.filter(
        user => getUsagePercentage(user) >= 90
    ).length;

    return (
        <div className="admin-layout">

            {/* SIDEBAR */}
            <aside className="admin-sidebar">

                <Link to="/admin/dashboard" className="admin-logo">
                    <span className="admin-logo-icon">☁</span>
                    <span>NimbusVault</span>
                </Link>

                <nav className="admin-navigation">

                    <p className="admin-nav-heading">ADMIN</p>

                    <NavLink
                        to="/admin/dashboard"
                        end
                        className={({ isActive }) =>
                            `admin-nav-link ${isActive ? 'active' : ''}`
                        }
                    >
                        <span className="admin-nav-icon">👥</span>
                        Overview
                    </NavLink>

                    <NavLink
                        to="/admin/users"
                        className={({ isActive }) =>
                            `admin-nav-link ${isActive ? 'active' : ''}`
                        }
                    >
                        <span className="admin-nav-icon">👤</span>
                        Users
                    </NavLink>

                    <NavLink
                        to="/admin/storage"
                        className={({ isActive }) =>
                            `admin-nav-link ${isActive ? 'active' : ''}`
                        }
                    >
                        <span className="admin-nav-icon">💾</span>
                        Storage
                    </NavLink>

                    <NavLink
                        to="/admin/activity-logs"
                        className={({ isActive }) =>
                            `admin-nav-link ${isActive ? 'active' : ''}`
                        }
                    >
                        <span className="admin-nav-icon">📊</span>
                        Activity Logs
                    </NavLink>

                </nav>

                <div className="admin-sidebar-footer">
                    <p>Secure Cloud Storage</p>
                    <small>© 2026 NimbusVault</small>
                </div>

            </aside>

            {/* MAIN CONTENT */}
            <main className="admin-main">

                {/* TOPBAR */}
                <header className="admin-topbar">

                    <div className="admin-search">
                        <span>⌕</span>
                        <input
                            type="text"
                            placeholder="Search users..."
                            value={search}
                            onChange={event => setSearch(event.target.value)}
                        />
                    </div>

                    <div className="admin-account">

                        <span className="admin-avatar">
                            {adminInitial}
                        </span>

                        <span className="admin-account-name">
                            {adminName}
                        </span>

                        <button
                            type="button"
                            className="admin-signout"
                            onClick={logout}
                        >
                            Sign out
                        </button>

                    </div>

                </header>

                {/* PAGE CONTENT */}
                <div className="admin-content">

                    <div className="admin-page-heading">
                        <h1>Storage Management</h1>
                        <p>
                            Monitor storage usage and allocation across user accounts.
                        </p>
                    </div>

                    {error && (
                        <div className="admin-error" role="alert">
                            {error}
                        </div>
                    )}

                    {loading ? (
                        <div className="admin-loading">
                            Loading storage information...
                        </div>
                    ) : (
                        <>
                            {/* STORAGE SUMMARY */}
                            <section className="admin-storage-stats">

                                <div className="admin-storage-card">
                                    <div className="admin-storage-card-icon allocated">
                                        💾
                                    </div>
                                    <p>Total Allocated</p>
                                    <h2>{formatStorage(storageStats.allocated)}</h2>
                                </div>

                                <div className="admin-storage-card">
                                    <div className="admin-storage-card-icon used">
                                        📁
                                    </div>
                                    <p>Total Used</p>
                                    <h2>{formatStorage(storageStats.used)}</h2>
                                </div>

                                <div className="admin-storage-card">
                                    <div className="admin-storage-card-icon remaining">
                                        ☁
                                    </div>
                                    <p>Remaining Storage</p>
                                    <h2>{formatStorage(remainingStorage)}</h2>
                                </div>

                                <div className="admin-storage-card">
                                    <div className="admin-storage-card-icon warning">
                                        ⚠
                                    </div>
                                    <p>Users Near Storage Limit</p>
                                    <h2>{usersNearLimit}</h2>
                                </div>

                            </section>

                            {/* OVERALL STORAGE */}
                            <section className="admin-panel admin-storage-overview">

                                <div className="admin-panel-heading">
                                    <div>
                                        <h2>Overall Storage Usage</h2>
                                        <p>Combined storage usage of regular users</p>
                                    </div>

                                    <strong>
                                        {overallPercentage.toFixed(1)}%
                                    </strong>
                                </div>

                                <div className="admin-storage-progress">
                                    <div
                                        className="admin-storage-progress-fill"
                                        style={{
                                            width: `${overallPercentage}%`
                                        }}
                                    />
                                </div>

                                <div className="admin-storage-overview-footer">
                                    <span>
                                        Used: {formatStorage(storageStats.used)}
                                    </span>
                                    <span>
                                        Allocated: {formatStorage(storageStats.allocated)}
                                    </span>
                                </div>

                            </section>

                            {/* USER STORAGE TABLE */}
                            <section className="admin-panel">

                                <div className="admin-panel-heading">
                                    <div>
                                        <h2>User Storage Details</h2>
                                        <p>Individual storage usage by user</p>
                                    </div>

                                    <span className="admin-record-count">
                                        {filteredUsers.length} users
                                    </span>
                                </div>

                                <div className="admin-table-wrapper">

                                    <table className="admin-storage-table">

                                        <thead>
                                            <tr>
                                                <th>User</th>
                                                <th>Used Storage</th>
                                                <th>Storage Limit</th>
                                                <th>Remaining</th>
                                                <th>Usage</th>
                                            </tr>
                                        </thead>

                                        <tbody>

                                            {filteredUsers.length === 0 ? (
                                                <tr>
                                                    <td colSpan="5" className="admin-empty">
                                                        No users found.
                                                    </td>
                                                </tr>
                                            ) : (
                                                filteredUsers.map(user => {
                                                    const used =
                                                        Number(user.storageUsed) || 0;

                                                    const limit =
                                                        Number(user.storageLimit) || 0;

                                                    const remaining = Math.max(
                                                        limit - used,
                                                        0
                                                    );

                                                    const percentage =
                                                        getUsagePercentage(user);

                                                    const usageClass =
                                                        getUsageClass(percentage);

                                                    return (
                                                        <tr key={user.id}>

                                                            <td>
                                                                <div className="admin-user-details">
                                                                    <strong>{user.name}</strong>
                                                                    <span>{user.email}</span>
                                                                </div>
                                                            </td>

                                                            <td>
                                                                {formatStorage(used)}
                                                            </td>

                                                            <td>
                                                                {formatStorage(limit)}
                                                            </td>

                                                            <td>
                                                                {formatStorage(remaining)}
                                                            </td>

                                                            <td>
                                                                <div className="admin-user-storage-usage">

                                                                    <div className="admin-user-storage-progress">
                                                                        <div
                                                                            className={`admin-user-storage-fill ${usageClass}`}
                                                                            style={{
                                                                                width: `${percentage}%`
                                                                            }}
                                                                        />
                                                                    </div>

                                                                    <span className={`admin-user-storage-percentage ${usageClass}`}>
                                                                        {percentage.toFixed(1)}%
                                                                    </span>

                                                                </div>
                                                            </td>

                                                        </tr>
                                                    );
                                                })
                                            )}

                                        </tbody>

                                    </table>

                                </div>

                            </section>
                        </>
                    )}

                </div>

            </main>

        </div>
    );
}

export default AdminStorage;
