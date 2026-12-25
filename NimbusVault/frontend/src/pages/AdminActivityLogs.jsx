
import { useCallback, useEffect, useMemo, useState } from 'react';
import { NavLink } from 'react-router-dom';
import apiRequest, { logout } from '../services/api';
import './AdminDashboard.css';
import './AdminActivityLogs.css';

function AdminActivityLogs() {
    const [activities, setActivities] = useState([]);
    const [searchTerm, setSearchTerm] = useState('');
    const [selectedType, setSelectedType] = useState('ALL');
    const [loading, setLoading] = useState(true);
    const [error, setError] = useState('');

    const user = useMemo(() => {
        try {
            return JSON.parse(sessionStorage.getItem('user') || '{}');
        } catch {
            return {};
        }
    }, []);

    const fetchActivities = useCallback(async () => {
        try {
            setLoading(true);
            setError('');

            const response = await apiRequest('/admin/activity-logs');

            setActivities(Array.isArray(response) ? response : []);
        } catch (err) {
            setError(err.message || 'Failed to load activity logs.');
        } finally {
            setLoading(false);
        }
    }, []);

    useEffect(() => {
        fetchActivities();
    }, [fetchActivities]);

    const activityTypes = useMemo(() => [
        'ALL',
        ...new Set(
            activities
                .map(activity => activity.activityType)
                .filter(Boolean)
        )
    ], [activities]);

    const filteredActivities = useMemo(() => {
        const search = searchTerm.toLowerCase().trim();

        return activities
            .filter(activity => {
                const matchesSearch =
                    (activity.userEmail || '').toLowerCase().includes(search) ||
                    (activity.description || '').toLowerCase().includes(search) ||
                    (activity.userId || '').toLowerCase().includes(search);

                const matchesType =
                    selectedType === 'ALL' ||
                    activity.activityType === selectedType;

                return matchesSearch && matchesType;
            })
            .sort((a, b) =>
                new Date(b.createdAt) - new Date(a.createdAt)
            );
    }, [activities, searchTerm, selectedType]);

    function formatDate(dateValue) {
        if (!dateValue) return 'N/A';

        const date = new Date(dateValue);

        if (Number.isNaN(date.getTime())) return 'N/A';

        return date.toLocaleString('en-IN', {
            day: '2-digit',
            month: 'short',
            year: 'numeric',
            hour: '2-digit',
            minute: '2-digit',
            second: '2-digit'
        });
    }

    function getActivityClass(type) {
        const normalizedType = (type || '').toLowerCase();

        if (normalizedType.includes('login')) return 'activity-login';
        if (normalizedType.includes('upload')) return 'activity-upload';
        if (normalizedType.includes('download')) return 'activity-download';
        if (normalizedType.includes('share')) return 'activity-share';
        if (normalizedType.includes('delete')) return 'activity-delete';
        if (normalizedType.includes('register')) return 'activity-register';

        return 'activity-default';
    }

    return (
        <div className="admin-layout activity-logs-page">

            {/* SIDEBAR */}
            <aside className="admin-sidebar">

                <div className="admin-logo">
                    <h2>NimbusVault</h2>
                    <span>Admin Panel</span>
                </div>

                <nav className="admin-nav">

                    <NavLink
                        to="/admin/dashboard"
                        end
                        className={({ isActive }) =>
                            `admin-nav-link ${isActive ? 'active' : ''}`
                        }
                    >
                        Overview
                    </NavLink>

                    <NavLink
                        to="/admin/users"
                        className={({ isActive }) =>
                            `admin-nav-link ${isActive ? 'active' : ''}`
                        }
                    >
                        Users
                    </NavLink>

                    <NavLink
                        to="/admin/storage"
                        className={({ isActive }) =>
                            `admin-nav-link ${isActive ? 'active' : ''}`
                        }
                    >
                        Storage
                    </NavLink>

                    <NavLink
                        to="/admin/activity-logs"
                        className={({ isActive }) =>
                            `admin-nav-link ${isActive ? 'active' : ''}`
                        }
                    >
                        Activity Logs
                    </NavLink>

                </nav>

                <div className="admin-sidebar-footer">
                    <p>Administrator</p>
                    <p>{user.email || 'Admin Account'}</p>

                    <button
                        type="button"
                        className="admin-logout"
                        onClick={logout}
                    >
                        Sign Out
                    </button>

                    <small>© 2026 NimbusVault</small>
                </div>

            </aside>

            {/* MAIN CONTENT */}
            <main className="admin-main">

                {/* TOPBAR */}
                <header className="admin-topbar">

                    <div>
                        <h1>Activity Logs</h1>
                        <p>Monitor and review user activities.</p>
                    </div>

                    <div className="admin-account">
                        <span className="admin-avatar">
                            {(user.name || 'A').charAt(0).toUpperCase()}
                        </span>

                        <span>
                            {user.name || 'Administrator'}
                        </span>
                    </div>

                </header>

                {/* ACTIVITY CONTENT */}
                <section className="activity-content">

                    {/* SUMMARY */}
                    <div className="activity-summary">

                        <div className="activity-summary-card">
                            <span>Total Activities</span>
                            <h2>{activities.length}</h2>
                        </div>

                        <div className="activity-summary-card">
                            <span>Filtered Results</span>
                            <h2>{filteredActivities.length}</h2>
                        </div>

                    </div>

                    {/* SEARCH AND FILTER */}
                    <div className="activity-toolbar">

                        <input
                            type="search"
                            placeholder="Search email, description or user ID..."
                            value={searchTerm}
                            onChange={event =>
                                setSearchTerm(event.target.value)
                            }
                        />

                        <select
                            value={selectedType}
                            onChange={event =>
                                setSelectedType(event.target.value)
                            }
                        >
                            {activityTypes.map(type => (
                                <option key={type} value={type}>
                                    {type === 'ALL' ? 'All Activities' : type}
                                </option>
                            ))}
                        </select>

                        <button
                            type="button"
                            className="activity-refresh-button"
                            onClick={fetchActivities}
                            disabled={loading}
                        >
                            {loading ? 'Loading...' : 'Refresh'}
                        </button>

                    </div>

                    {/* ACTIVITY TABLE */}
                    <div className="activity-table-container">

                        {loading ? (
                            <div className="activity-message">
                                Loading activity logs...
                            </div>
                        ) : error ? (
                            <div className="activity-error">
                                <p>{error}</p>

                                <button
                                    type="button"
                                    onClick={fetchActivities}
                                >
                                    Try Again
                                </button>
                            </div>
                        ) : filteredActivities.length === 0 ? (
                            <div className="activity-message">
                                No activity logs found.
                            </div>
                        ) : (
                            <table className="activity-table">

                                <thead>
                                    <tr>
                                        <th>#</th>
                                        <th>User Email</th>
                                        <th>Activity</th>
                                        <th>Description</th>
                                        <th>Date &amp; Time</th>
                                    </tr>
                                </thead>

                                <tbody>
                                    {filteredActivities.map((activity, index) => (
                                        <tr key={activity.id}>
                                            <td>{index + 1}</td>

                                            <td className="activity-email">
                                                {activity.userEmail || 'Unknown User'}
                                            </td>

                                            <td>
                                                <span
                                                    className={`activity-log-badge ${getActivityClass(activity.activityType)}`}
                                                >
                                                    {activity.activityType || 'UNKNOWN'}
                                                </span>
                                            </td>

                                            <td className="activity-description">
                                                {activity.description || 'No description'}
                                            </td>

                                            <td className="activity-date">
                                                {formatDate(activity.createdAt)}
                                            </td>
                                        </tr>
                                    ))}
                                </tbody>

                            </table>
                        )}

                    </div>

                </section>

            </main>

        </div>
    );
}

export default AdminActivityLogs;
