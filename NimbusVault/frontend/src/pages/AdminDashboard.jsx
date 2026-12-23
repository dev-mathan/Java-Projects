
import { useEffect, useMemo, useState } from 'react';
import { NavLink } from 'react-router-dom';
import apiRequest, { logout } from '../services/api';
import './AdminDashboard.css';

function AdminDashboard() {
    const [users, setUsers] = useState([]);
    const [activities, setActivities] = useState([]);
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

    const displayName =
        storedUser.name ||
        storedUser.fullName ||
        storedUser.username ||
        'Admin';

    const displayInitial = displayName.charAt(0).toUpperCase();

    useEffect(() => {
        async function loadDashboard() {
            try {
                setLoading(true);
                setError('');

                const [usersData, activitiesData] = await Promise.all([
                    apiRequest('/admin/users'),
                    apiRequest('/admin/activity-logs')
                ]);

                setUsers(Array.isArray(usersData) ? usersData : []);
                setActivities(
                    Array.isArray(activitiesData) ? activitiesData : []
                );
            } catch (err) {
                setError(err.message || 'Unable to load admin dashboard.');
            } finally {
                setLoading(false);
            }
        }

        loadDashboard();
    }, []);

    const stats = useMemo(() => ({
        total: users.length,
        active: users.filter(user => user.enabled === true).length,
        disabled: users.filter(user => user.enabled === false).length,
        admins: users.filter(user => user.role === 'ADMIN').length,
        emailVerified: users.filter(
            user => user.emailVerified === true
        ).length,
        mobileVerified: users.filter(
            user => user.mobileVerified === true
        ).length
    }), [users]);

    const filteredActivities = useMemo(() => {
        const keyword = search.trim().toLowerCase();

        if (!keyword) return activities;

        return activities.filter(activity =>
            [
                activity.userEmail,
                activity.activityType,
                activity.description
            ].some(value =>
                String(value || '').toLowerCase().includes(keyword)
            )
        );
    }, [activities, search]);

    function formatDate(dateValue) {
        if (!dateValue) return '—';

        const date = new Date(dateValue);

        if (Number.isNaN(date.getTime())) return '—';

        return date.toLocaleString();
    }

    return (
        <div className="admin-layout">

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
                        href="#overview"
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
                            placeholder="Search activities..."
                            value={search}
                            onChange={event => setSearch(event.target.value)}
                        />
                    </div>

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

                {/* DASHBOARD CONTENT */}
                <div className="admin-content">

                    <div className="admin-page-heading">
                        <h1>Dashboard</h1>

                        <p>
                            Welcome to NimbusVault Admin Dashboard.
                            Monitor users and platform activities.
                        </p>
                    </div>

                    {error && (
                        <div className="admin-error" role="alert">
                            {error}
                        </div>
                    )}

                    {loading ? (
                        <div className="admin-loading">
                            Loading dashboard information...
                        </div>
                    ) : (
                        <>

                            {/* STATISTICS */}
                            <section className="admin-stats-grid">

                                <div className="admin-stat-card">
                                    <div className="admin-stat-heading">
                                        Total Users
                                        <span className="stat-icon purple">👥</span>
                                    </div>

                                    <h2>{stats.total}</h2>
                                    <p>Registered accounts</p>
                                </div>

                                <div className="admin-stat-card">
                                    <div className="admin-stat-heading">
                                        Active Users
                                        <span className="stat-icon green">✓</span>
                                    </div>

                                    <h2>{stats.active}</h2>
                                    <p>Enabled accounts</p>
                                </div>

                                <div className="admin-stat-card">
                                    <div className="admin-stat-heading">
                                        Disabled Users
                                        <span className="stat-icon red">!</span>
                                    </div>

                                    <h2>{stats.disabled}</h2>
                                    <p>Disabled accounts</p>
                                </div>

                                <div className="admin-stat-card">
                                    <div className="admin-stat-heading">
                                        Admin Accounts
                                        <span className="stat-icon purple">♟</span>
                                    </div>

                                    <h2>{stats.admins}</h2>
                                    <p>Administrator accounts</p>
                                </div>

                            </section>

                            {/* USER OVERVIEW */}
                            <section
                                className="admin-panel"
                                id="overview"
                            >

                                <div className="admin-panel-heading">
                                    <h2>User Overview</h2>
                                    <p>Account verification summary</p>
                                </div>

                                <div className="admin-verification-grid">

                                    <div className="admin-verification-item">
                                        <span className="verification-dot blue" />

                                        <div>
                                            <h3>{stats.total}</h3>
                                            <p>Total registered users</p>
                                        </div>
                                    </div>

                                    <div className="admin-verification-item">
                                        <span className="verification-dot green" />

                                        <div>
                                            <h3>{stats.emailVerified}</h3>
                                            <p>Email verified users</p>
                                        </div>
                                    </div>

                                    <div className="admin-verification-item">
                                        <span className="verification-dot purple" />

                                        <div>
                                            <h3>{stats.mobileVerified}</h3>
                                            <p>Mobile verified users</p>
                                        </div>
                                    </div>

                                </div>

                            </section>

                            {/* RECENT ACTIVITIES */}
                            <section className="admin-panel admin-activities">

                                <div className="admin-panel-heading activity-heading">

                                    <div>
                                        <h2>Recent Activities</h2>
                                        <p>
                                            Latest activities performed on NimbusVault
                                        </p>
                                    </div>

                                    <span>
                                        {filteredActivities.length} records
                                    </span>

                                </div>

                                <div className="admin-table-wrapper">

                                    <table className="admin-table">

                                        <thead>
                                            <tr>
                                                <th>User</th>
                                                <th>Activity</th>
                                                <th>Description</th>
                                                <th>Date &amp; Time</th>
                                            </tr>
                                        </thead>

                                        <tbody>

                                            {filteredActivities.length === 0 ? (
                                                <tr>
                                                    <td
                                                        colSpan="4"
                                                        className="admin-empty"
                                                    >
                                                        No activity records found.
                                                    </td>
                                                </tr>
                                            ) : (
                                                filteredActivities.map(activity => (
                                                    <tr key={activity.id}>

                                                        <td>
                                                            {activity.userEmail || 'Unknown user'}
                                                        </td>

                                                        <td>
                                                            <span className="activity-badge">
                                                                {activity.activityType || '—'}
                                                            </span>
                                                        </td>

                                                        <td>
                                                            {activity.description || '—'}
                                                        </td>

                                                        <td>
                                                            {formatDate(activity.createdAt)}
                                                        </td>

                                                    </tr>
                                                ))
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

export default AdminDashboard;
