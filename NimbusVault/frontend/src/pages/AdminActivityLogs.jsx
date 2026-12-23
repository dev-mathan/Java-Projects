
import { useCallback, useEffect, useMemo, useState } from 'react';
import { Link, NavLink } from 'react-router-dom';
import apiRequest, { logout } from '../services/api';
import './AdminDashboard.css';
import './AdminActivityLogs.css';

function AdminActivityLogs() {
    const [activities, setActivities] = useState([]);
    const [searchTerm, setSearchTerm] = useState('');
    const [selectedType, setSelectedType] = useState('ALL');
    const [loading, setLoading] = useState(true);
    const [error, setError] = useState('');

    const user = JSON.parse(sessionStorage.getItem('user') || '{}');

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

    const activityTypes = useMemo(() => {
        return [
            'ALL',
            ...new Set(
                activities
                    .map(activity => activity.activityType)
                    .filter(Boolean)
            )
        ];
    }, [activities]);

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
            .sort((a, b) => {
                return new Date(b.createdAt) - new Date(a.createdAt);
            });
    }, [activities, searchTerm, selectedType]);

    const formatDate = (dateValue) => {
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
    };

    const getActivityClass = (type) => {
        const normalizedType = (type || '').toLowerCase();

        if (normalizedType.includes('login')) return 'activity-login';
        if (normalizedType.includes('upload')) return 'activity-upload';
        if (normalizedType.includes('download')) return 'activity-download';
        if (normalizedType.includes('share')) return 'activity-share';
        if (normalizedType.includes('delete')) return 'activity-delete';
        if (normalizedType.includes('register')) return 'activity-register';

        return 'activity-default';
    };

    return (
        <div className="admin-dashboard">

            <aside className="admin-sidebar">
                <div className="admin-logo">
                    <h2>NimbusVault</h2>
                    <span>Admin Panel</span>
                </div>

                <nav className="admin-nav">
                    <NavLink to="/admin/dashboard" end>
                        Overview
                    </NavLink>

                    <NavLink to="/admin/users">
                        Users
                    </NavLink>

                    <NavLink to="/admin/storage">
                        Storage
                    </NavLink>

                    <NavLink to="/admin/activity-logs">
                        Activity Logs
                    </NavLink>
                </nav>

                <div className="admin-sidebar-bottom">
                    <span>Administrator</span>
                    <p>{user.email || 'Admin Account'}</p>
                    <button
                        className="admin-logout-button"
                        onClick={logout}
                    >
                        Sign Out
                    </button>
                </div>
            </aside>

            <main className="admin-main">

                <header className="admin-topbar">
                    <div>
                        <h1>Activity Logs</h1>
                        <p>Monitor and review user activities.</p>
                    </div>

                    <div className="admin-profile">
                        <span>{user.name || 'Administrator'}</span>
                    </div>
                </header>

                <section className="activity-content">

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

                    <div className="activity-toolbar">
                        <input
                            type="text"
                            placeholder="Search email, description or user ID..."
                            value={searchTerm}
                            onChange={(e) => setSearchTerm(e.target.value)}
                        />

                        <select
                            value={selectedType}
                            onChange={(e) => setSelectedType(e.target.value)}
                        >
                            {activityTypes.map(type => (
                                <option key={type} value={type}>
                                    {type === 'ALL' ? 'All Activities' : type}
                                </option>
                            ))}
                        </select>

                        <button
                            className="activity-refresh-button"
                            onClick={fetchActivities}
                            disabled={loading}
                        >
                            {loading ? 'Loading...' : 'Refresh'}
                        </button>
                    </div>

                    <div className="activity-table-container">
                        {loading ? (
                            <div className="activity-message">
                                Loading activity logs...
                            </div>
                        ) : error ? (
                            <div className="activity-error">
                                <p>{error}</p>
                                <button onClick={fetchActivities}>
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
                                        <th>Date & Time</th>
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
                                                    className={`activity-badge ${getActivityClass(activity.activityType)}`}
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
