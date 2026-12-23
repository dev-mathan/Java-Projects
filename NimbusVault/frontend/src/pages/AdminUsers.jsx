
import { useCallback, useEffect, useState } from 'react';
import { Link, NavLink } from 'react-router-dom';
import apiRequest, { logout } from '../services/api';
import './AdminUsers.css';

function AdminUsers() {
    const [users, setUsers] = useState([]);
    const [search, setSearch] = useState('');
    const [loading, setLoading] = useState(true);
    const [error, setError] = useState('');
    const [message, setMessage] = useState('');
    const [updatingUserId, setUpdatingUserId] = useState(null);

    const [selectedUser, setSelectedUser] = useState(null);
    const [newQuota, setNewQuota] = useState('');
    const [savingQuota, setSavingQuota] = useState(false);

    // ADMIN INFORMATION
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

    // LOAD USERS
    const loadUsers = useCallback(async () => {
        try {
            setLoading(true);
            setError('');

            const data = await apiRequest('/admin/users');
            setUsers(Array.isArray(data) ? data : []);
        } catch (err) {
            setError(err.message || 'Unable to load users.');
        } finally {
            setLoading(false);
        }
    }, []);

    useEffect(() => {
        loadUsers();
    }, [loadUsers]);

    // ENABLE / DISABLE USER
    async function handleAccountStatus(user) {
        const action = user.enabled ? 'disable' : 'enable';

        const confirmed = window.confirm(
            `Are you sure you want to ${action} ${user.name}'s account?`
        );

        if (!confirmed) return;

        try {
            setUpdatingUserId(user.id);
            setError('');
            setMessage('');

            const response = await apiRequest(
                `/admin/users/${user.id}/${action}`,
                { method: 'PUT' }
            );

            setMessage(
                typeof response === 'string'
                    ? response
                    : `User account ${action}d successfully.`
            );

            await loadUsers();
        } catch (err) {
            setError(err.message || `Unable to ${action} user.`);
        } finally {
            setUpdatingUserId(null);
        }
    }

    // OPEN QUOTA MODAL
    function openQuotaModal(user) {
        setSelectedUser(user);
        setNewQuota('');
        setError('');
        setMessage('');
    }

    // UPDATE STORAGE QUOTA
    async function handleQuotaSubmit(event) {
        event.preventDefault();

        const quotaInGb = Number(newQuota);

        if (!Number.isFinite(quotaInGb) || quotaInGb <= 0) {
            setError('Please enter a valid storage quota.');
            return;
        }

        if (!selectedUser) return;

        const storageLimit = Math.round(
            quotaInGb * 1024 * 1024 * 1024
        );

        try {
            setSavingQuota(true);
            setError('');
            setMessage('');

            const response = await apiRequest(
                `/admin/users/${selectedUser.id}/quota`,
                {
                    method: 'PUT',
                    headers: {
                        'Content-Type': 'application/json'
                    },
                    body: JSON.stringify({ storageLimit })
                }
            );

            setMessage(
                typeof response === 'string'
                    ? response
                    : 'Storage quota updated successfully.'
            );

            setSelectedUser(null);
            setNewQuota('');

            await loadUsers();
        } catch (err) {
            setError(err.message || 'Unable to update storage quota.');
        } finally {
            setSavingQuota(false);
        }
    }

    // VERIFICATION STATUS
    function formatVerification(user) {
        if (user.emailVerified && user.mobileVerified) {
            return 'Email and mobile';
        }

        if (user.emailVerified) {
            return 'Email only';
        }

        if (user.mobileVerified) {
            return 'Mobile only';
        }

        return 'Not verified';
    }

    // USER ROLE
    function formatRole(role) {
        return role || 'USER';
    }

    // SEARCH FILTER
    const filteredUsers = users.filter((user) => {
        const searchText = search.toLowerCase();

        return (
            (user.name || '').toLowerCase().includes(searchText) ||
            (user.email || '').toLowerCase().includes(searchText) ||
            (user.role || '').toLowerCase().includes(searchText)
        );
    });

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
                        end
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
                        <span className="admin-nav-icon">📋</span>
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
                            onChange={(event) =>
                                setSearch(event.target.value)
                            }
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
                        <h1>Users</h1>

                        <p>
                            Manage registered users, account status and storage quotas.
                        </p>
                    </div>

                    {message && (
                        <div className="admin-success" role="status">
                            {message}
                        </div>
                    )}

                    {error && (
                        <div className="admin-error" role="alert">
                            {error}
                        </div>
                    )}

                    {/* USERS TABLE */}
                    <section className="admin-panel">

                        <div className="admin-panel-heading">

                            <div>
                                <h2>All Users</h2>
                                <p>Manage NimbusVault accounts</p>
                            </div>

                            <span className="admin-record-count">
                                {filteredUsers.length} users
                            </span>

                        </div>

                        {loading ? (
                            <div className="admin-loading">
                                Loading users...
                            </div>
                        ) : (
                            <div className="admin-table-wrapper">

                                <table className="admin-users-table">

                                    <thead>
                                        <tr>
                                            <th>User</th>
                                            <th>Role</th>
                                            <th>Status</th>
                                            <th>Verified</th>
                                            <th>Actions</th>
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
                                            filteredUsers.map((user) => (
                                                <tr key={user.id}>

                                                    <td>
                                                        <div className="admin-user-details">
                                                            <strong>{user.name}</strong>
                                                            <span>{user.email}</span>
                                                        </div>
                                                    </td>

                                                    <td>{formatRole(user.role)}</td>

                                                    <td>
                                                        <span
                                                            className={`admin-user-status ${
                                                                user.enabled
                                                                    ? 'enabled'
                                                                    : 'disabled'
                                                            }`}
                                                        >
                                                            {user.enabled ? 'Enabled' : 'Disabled'}
                                                        </span>
                                                    </td>

                                                    <td>{formatVerification(user)}</td>

                                                    <td>
                                                        <div className="admin-user-actions">

                                                            <button
                                                                type="button"
                                                                className={`admin-action-button ${
                                                                    user.enabled
                                                                        ? 'disable-button'
                                                                        : 'enable-button'
                                                                }`}
                                                                disabled={updatingUserId === user.id}
                                                                onClick={() =>
                                                                    handleAccountStatus(user)
                                                                }
                                                            >
                                                                {updatingUserId === user.id
                                                                    ? 'Please wait...'
                                                                    : user.enabled
                                                                        ? 'Disable'
                                                                        : 'Enable'}
                                                            </button>

                                                            <button
                                                                type="button"
                                                                className="admin-action-button quota-button"
                                                                onClick={() =>
                                                                    openQuotaModal(user)
                                                                }
                                                            >
                                                                Change quota
                                                            </button>

                                                        </div>
                                                    </td>

                                                </tr>
                                            ))
                                        )}

                                    </tbody>

                                </table>

                            </div>
                        )}

                    </section>

                </div>

            </main>

            {/* CHANGE QUOTA MODAL */}
            {selectedUser && (
                <div className="admin-modal-overlay">

                    <div className="admin-modal">

                        <h2>Change Storage Quota</h2>

                        <p>
                            Update the storage limit for{' '}
                            <strong>{selectedUser.name}</strong>.
                        </p>

                        <form onSubmit={handleQuotaSubmit}>

                            <label htmlFor="storageQuota">
                                New storage quota (GB)
                            </label>

                            <input
                                id="storageQuota"
                                type="number"
                                min="0.1"
                                step="0.1"
                                placeholder="Example: 2"
                                value={newQuota}
                                onChange={(event) =>
                                    setNewQuota(event.target.value)
                                }
                                required
                            />

                            <div className="admin-modal-actions">

                                <button
                                    type="button"
                                    className="admin-modal-cancel"
                                    onClick={() => setSelectedUser(null)}
                                    disabled={savingQuota}
                                >
                                    Cancel
                                </button>

                                <button
                                    type="submit"
                                    className="admin-modal-save"
                                    disabled={savingQuota}
                                >
                                    {savingQuota ? 'Saving...' : 'Save quota'}
                                </button>

                            </div>

                        </form>

                    </div>

                </div>
            )}

        </div>
    );
}

export default AdminUsers;
