
import { useCallback, useEffect, useMemo, useState } from 'react';
import { NavLink } from 'react-router-dom';
import apiRequest, { logout } from '../services/api';
import './AdminDashboard.css';
import './AdminUsers.css';

function AdminUsers() {
    const [users, setUsers] = useState([]);
    const [search, setSearch] = useState('');
    const [filter, setFilter] = useState('ALL');

    const [loading, setLoading] = useState(true);
    const [error, setError] = useState('');
    const [message, setMessage] = useState('');

    const [updatingUserId, setUpdatingUserId] = useState(null);

    const [selectedUser, setSelectedUser] = useState(null);
    const [newQuota, setNewQuota] = useState('1');
    const [quotaUnit, setQuotaUnit] = useState('GB');
    const [savingQuota, setSavingQuota] = useState(false);
    const [quotaError, setQuotaError] = useState('');

    // GET LOGGED-IN ADMIN FROM CURRENT TAB SESSION
    const storedUser = useMemo(() => {
        try {
            return JSON.parse(sessionStorage.getItem('user') || '{}');
        } catch {
            return {};
        }
    }, []);

    const displayName =
        storedUser.name ||
        storedUser.fullName ||
        storedUser.username ||
        storedUser.email ||
        'Admin';

    const displayInitial = displayName.charAt(0).toUpperCase();

    // LOAD USERS
    const loadUsers = useCallback(async () => {
        try {
            setLoading(true);
            setError('');

            const response = await apiRequest('/admin/users');

            setUsers(Array.isArray(response) ? response : []);
        } catch (err) {
            setError(err.message || 'Unable to load users.');
        } finally {
            setLoading(false);
        }
    }, []);

    useEffect(() => {
        loadUsers();
    }, [loadUsers]);

    // SEARCH AND FILTER USERS
    const filteredUsers = useMemo(() => {
        const searchText = search.trim().toLowerCase();

        return users.filter(user => {
            const matchesSearch =
                (user.name || '').toLowerCase().includes(searchText) ||
                (user.email || '').toLowerCase().includes(searchText);

            let matchesFilter = true;

            switch (filter) {
                case 'ENABLED':
                    matchesFilter = Boolean(user.enabled);
                    break;

                case 'DISABLED':
                    matchesFilter = !user.enabled;
                    break;

                case 'ADMINS':
                    matchesFilter = user.role === 'ADMIN';
                    break;

                case 'NOT_VERIFIED':
                    matchesFilter = !user.emailVerified;
                    break;

                default:
                    matchesFilter = true;
            }

            return matchesSearch && matchesFilter;
        });
    }, [users, search, filter]);

    // FORMAT STORAGE
    function formatBytes(bytes) {
        const value = Number(bytes) || 0;

        if (value <= 0) return '0 B';

        const units = ['B', 'KB', 'MB', 'GB', 'TB'];

        const index = Math.min(
            Math.floor(Math.log(value) / Math.log(1024)),
            units.length - 1
        );

        return `${(value / Math.pow(1024, index)).toFixed(2)} ${units[index]}`;
    }

    // STORAGE USAGE PERCENTAGE
    function getStoragePercentage(user) {
        const used = Number(user.storageUsed) || 0;
        const limit = Number(user.storageLimit) || 0;

        if (limit <= 0) return 0;

        return Math.min((used / limit) * 100, 100);
    }

    // VERIFICATION STATUS
    function formatVerification(user) {
        if (user.emailVerified && user.mobileVerified) {
            return 'Email verified · Mobile verified';
        }

        if (user.emailVerified) {
            return 'Email verified · Mobile not verified';
        }

        if (user.mobileVerified) {
            return 'Email not verified · Mobile verified';
        }

        return 'Not verified';
    }

    // ENABLE / DISABLE USER
    async function handleAccountStatus(user) {
        const action = user.enabled ? 'disable' : 'enable';

        const confirmed = window.confirm(
            `Are you sure you want to ${action} ${user.name || 'this user'}'s account?`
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

    // PROMOTE / DEMOTE USER ROLE
    async function handleRoleChange(user) {
        const isAdmin = user.role === 'ADMIN';
        const action = isAdmin ? 'demote' : 'promote';
        const newRole = isAdmin ? 'USER' : 'ADMIN';

        const confirmed = window.confirm(
            `Are you sure you want to change ${user.name || 'this user'}'s role from ${user.role || 'USER'} to ${newRole}?`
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
                    : `User role successfully changed to ${newRole}.`
            );

            await loadUsers();
        } catch (err) {
            setError(err.message || `Unable to change user role to ${newRole}.`);
        } finally {
            setUpdatingUserId(null);
        }
    }

    // OPEN QUOTA MODAL
    function openQuotaModal(user) {
        setSelectedUser(user);
        setNewQuota('1');
        setQuotaUnit('GB');
        setQuotaError('');
        setError('');
        setMessage('');
    }

    // CLOSE QUOTA MODAL
    function closeQuotaModal() {
        if (savingQuota) return;

        setSelectedUser(null);
        setQuotaError('');
    }

    // UPDATE STORAGE QUOTA
    async function handleQuotaSubmit(event) {
        event.preventDefault();

        if (!selectedUser) return;

        const amount = Number(newQuota);

        if (!Number.isFinite(amount) || amount <= 0) {
            setQuotaError('Enter a valid storage quota greater than zero.');
            return;
        }

        const multiplier = quotaUnit === 'GB'
            ? 1024 ** 3
            : 1024 ** 2;

        const storageLimit = Math.round(amount * multiplier);
        const used = Number(selectedUser.storageUsed) || 0;

        if (!Number.isSafeInteger(storageLimit) || storageLimit <= 0) {
            setQuotaError('The storage quota is too large or invalid.');
            return;
        }

        if (storageLimit < used) {
            setQuotaError(
                `The quota cannot be lower than the ${formatBytes(used)} already used.`
            );
            return;
        }

        try {
            setSavingQuota(true);
            setQuotaError('');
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
            await loadUsers();
        } catch (err) {
            setQuotaError(
                err.message || 'Unable to update storage quota.'
            );
        } finally {
            setSavingQuota(false);
        }
    }

    // FILTER OPTIONS
    const filters = [
        { label: 'All', value: 'ALL' },
        { label: 'Enabled', value: 'ENABLED' },
        { label: 'Disabled', value: 'DISABLED' },
        { label: 'Admins', value: 'ADMINS' },
        { label: 'Not verified', value: 'NOT_VERIFIED' }
    ];

    return (
        <div className="admin-layout users-page">

            {/* SIDEBAR */}
            <aside className="admin-sidebar">

                <div className="admin-logo">
                    <span className="admin-logo-icon">☁</span>
                    <span>NimbusVault</span>
                </div>

                <nav className="admin-nav">

                    <p className="admin-nav-label">
                        WORKSPACE
                    </p>

                    <NavLink
                        to="/admin/dashboard"
                        end
                        className={({ isActive }) =>
                            `admin-nav-link ${isActive ? 'active' : ''}`
                        }
                    >
                        <span className="admin-nav-icon">▦</span>
                        Dashboard
                    </NavLink>

                    <p className="admin-nav-label admin-section-label">
                        ADMIN
                    </p>

                    <a
                        href="/admin/dashboard#overview"
                        className="admin-nav-link"
                    >
                        <span className="admin-nav-icon">📊</span>
                        Overview
                    </a>

                    <NavLink
                        to="/admin/users"
                        className={({ isActive }) =>
                            `admin-nav-link ${isActive ? 'active' : ''}`
                        }
                    >
                        <span className="admin-nav-icon">👥</span>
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
                            type="search"
                            placeholder="Search users..."
                            value={search}
                            onChange={event => setSearch(event.target.value)}
                            aria-label="Search users"
                        />
                    </div>

                    {/* ADMIN ACCOUNT */}
                    <div className="admin-account">

                        <span className="admin-avatar">
                            {displayInitial}
                        </span>

                        <span className="admin-account-name">
                            {displayName}
                        </span>

                        <button
                            type="button"
                            onClick={logout}
                            className="admin-logout"
                        >
                            Sign out
                        </button>

                    </div>

                </header>

                {/* USERS CONTENT */}
                <div className="admin-content">

                    <div className="admin-page-heading">
                        <h1>Users</h1>

                        <p>
                            Search, review and manage every account.
                            Monitor account status, roles and storage usage.
                        </p>
                    </div>

                    {message && (
                        <div className="admin-success" role="status">
                            {message}
                        </div>
                    )}

                    {error && (
                        <div className="users-error" role="alert">
                            <span>{error}</span>

                            <button
                                type="button"
                                onClick={loadUsers}
                                disabled={loading}
                            >
                                {loading ? 'Loading...' : 'Retry'}
                            </button>
                        </div>
                    )}

                    {/* USER FILTERS */}
                    <div className="users-toolbar">

                        <div className="users-filter-list">
                            {filters.map(item => (
                                <button
                                    type="button"
                                    key={item.value}
                                    className={
                                        filter === item.value ? 'selected' : ''
                                    }
                                    onClick={() => setFilter(item.value)}
                                >
                                    {item.label}
                                </button>
                            ))}
                        </div>

                    </div>

                    {/* USERS TABLE */}
                    <section className="users-table-card">

                        <div className="users-table-heading">

                            <div>
                                <h2>User Storage Details</h2>
                                <p>
                                    Individual account information and storage usage
                                </p>
                            </div>

                            <span>{filteredUsers.length} users</span>

                        </div>

                        <div className="users-table-scroll">

                            <table className="admin-users-table">

                                <thead>
                                    <tr>
                                        <th>User</th>
                                        <th>Role</th>
                                        <th>Status</th>
                                        <th>Verified</th>
                                        <th>Storage</th>
                                        <th>Actions</th>
                                    </tr>
                                </thead>

                                <tbody>

                                    {loading ? (
                                        <tr>
                                            <td colSpan="6" className="users-state">
                                                Loading users...
                                            </td>
                                        </tr>
                                    ) : filteredUsers.length === 0 ? (
                                        <tr>
                                            <td colSpan="6" className="users-empty">
                                                No users found.
                                            </td>
                                        </tr>
                                    ) : (
                                        filteredUsers.map(user => {
                                            const percentage =
                                                getStoragePercentage(user);

                                            return (
                                                <tr key={user.id}>

                                                    <td>
                                                        <div className="admin-user-details">
                                                            <strong>
                                                                {user.name || 'Unnamed user'}
                                                            </strong>
                                                            <span>
                                                                {user.email || 'No email'}
                                                            </span>
                                                        </div>
                                                    </td>

                                                    <td>
                                                        <span
                                                            className={`users-role-badge ${
                                                                user.role === 'ADMIN'
                                                                    ? 'admin'
                                                                    : 'user'
                                                            }`}
                                                        >
                                                            {user.role || 'USER'}
                                                        </span>
                                                    </td>

                                                    <td>
                                                        <span
                                                            className={`admin-user-status ${
                                                                user.enabled
                                                                    ? 'enabled'
                                                                    : 'disabled'
                                                            }`}
                                                        >
                                                            {user.enabled
                                                                ? 'Enabled'
                                                                : 'Disabled'}
                                                        </span>
                                                    </td>

                                                    <td className="users-verification">
                                                        {formatVerification(user)}
                                                    </td>

                                                    <td className="users-storage-cell">

                                                        <div className="users-storage-bar">
                                                            <span
                                                                className={
                                                                    percentage >= 90
                                                                        ? 'high'
                                                                        : ''
                                                                }
                                                                style={{
                                                                    width: `${percentage}%`
                                                                }}
                                                            />
                                                        </div>

                                                        <small>
                                                            {formatBytes(user.storageUsed)}
                                                            {' of '}
                                                            {formatBytes(user.storageLimit)}
                                                        </small>

                                                    </td>

                                                    <td>
                                                        <div className="admin-user-actions">

                                                            <button
                                                                type="button"
                                                                className={`users-status-button ${
                                                                    user.enabled
                                                                        ? 'disable'
                                                                        : 'enable'
                                                                }`}
                                                                disabled={
                                                                    updatingUserId === user.id
                                                                }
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
                                                                className="users-quota-button"
                                                                disabled={
                                                                    updatingUserId === user.id
                                                                }
                                                                onClick={() =>
                                                                    openQuotaModal(user)
                                                                }
                                                            >
                                                                Change quota
                                                            </button>

                                                            <button
                                                                type="button"
                                                                className={`users-role-button ${
                                                                    user.role === 'ADMIN'
                                                                        ? 'demote'
                                                                        : 'promote'
                                                                }`}
                                                                disabled={
                                                                    updatingUserId === user.id
                                                                }
                                                                onClick={() =>
                                                                    handleRoleChange(user)
                                                                }
                                                            >
                                                                {updatingUserId === user.id
                                                                    ? 'Please wait...'
                                                                    : user.role === 'ADMIN'
                                                                        ? 'Demote to USER'
                                                                        : 'Promote to ADMIN'}
                                                            </button>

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

                </div>

            </main>

            {/* CHANGE QUOTA MODAL */}
            {selectedUser && (
                <div
                    className="users-modal-overlay"
                    onMouseDown={event => {
                        if (
                            event.target === event.currentTarget &&
                            !savingQuota
                        ) {
                            closeQuotaModal();
                        }
                    }}
                >

                    <div
                        className="users-quota-modal"
                        role="dialog"
                        aria-modal="true"
                        aria-labelledby="quota-title"
                    >

                        <h2 id="quota-title">Change storage quota</h2>

                        <p>
                            {selectedUser.name || 'User'} (
                            {selectedUser.email || 'No email'}) is using{' '}
                            {formatBytes(selectedUser.storageUsed)} of{' '}
                            {formatBytes(selectedUser.storageLimit)}.
                        </p>

                        <div className="users-modal-progress">
                            <span
                                style={{
                                    width: `${getStoragePercentage(selectedUser)}%`
                                }}
                            />
                        </div>

                        <form onSubmit={handleQuotaSubmit}>

                            <label>Quick choices</label>

                            <div className="users-quick-choices">

                                {[
                                    { amount: '500', unit: 'MB' },
                                    { amount: '1', unit: 'GB' },
                                    { amount: '2', unit: 'GB' },
                                    { amount: '5', unit: 'GB' }
                                ].map(choice => (
                                    <button
                                        type="button"
                                        key={`${choice.amount}-${choice.unit}`}
                                        onClick={() => {
                                            setNewQuota(choice.amount);
                                            setQuotaUnit(choice.unit);
                                            setQuotaError('');
                                        }}
                                    >
                                        {choice.amount} {choice.unit}
                                    </button>
                                ))}

                            </div>

                            <label htmlFor="newQuota">
                                New storage limit
                            </label>

                            <div className="users-quota-input-row">

                                <input
                                    id="newQuota"
                                    type="number"
                                    min="0.01"
                                    step="any"
                                    value={newQuota}
                                    onChange={event => {
                                        setNewQuota(event.target.value);
                                        setQuotaError('');
                                    }}
                                    required
                                />

                                <select
                                    value={quotaUnit}
                                    onChange={event => {
                                        setQuotaUnit(event.target.value);
                                        setQuotaError('');
                                    }}
                                    aria-label="Storage unit"
                                >
                                    <option value="GB">GB</option>
                                    <option value="MB">MB</option>
                                </select>

                            </div>

                            <p className="users-quota-hint">
                                The new limit must be greater than zero
                                and cannot be lower than the storage already used.
                            </p>

                            {quotaError && (
                                <p className="users-modal-error" role="alert">
                                    {quotaError}
                                </p>
                            )}

                            <div className="users-modal-actions">

                                <button
                                    type="button"
                                    onClick={closeQuotaModal}
                                    disabled={savingQuota}
                                >
                                    Cancel
                                </button>

                                <button
                                    type="submit"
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
