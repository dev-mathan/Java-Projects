
import { Navigate, useLocation } from 'react-router-dom';

function ProtectedRoute({ allowedRoles = [], children }) {
    const location = useLocation();

    // Read authentication data from this tab's session.
    const accessToken = sessionStorage.getItem('accessToken');
    const storedUser = sessionStorage.getItem('user');

    if (!accessToken || !storedUser) {
        return (
            <Navigate
                to="/login"
                replace
                state={{ from: location }}
            />
        );
    }

    let user;

    try {
        user = JSON.parse(storedUser);

        if (
            !user ||
            !['USER', 'ADMIN'].includes(user.role)
        ) {
            throw new Error('Invalid user data.');
        }
    } catch {
        // Clear only this tab's authentication data.
        sessionStorage.removeItem('accessToken');
        sessionStorage.removeItem('refreshToken');
        sessionStorage.removeItem('user');

        return (
            <Navigate
                to="/login"
                replace
                state={{ from: location }}
            />
        );
    }

    // Check whether the user's role is allowed.
    if (!allowedRoles.includes(user.role)) {
        if (user.role === 'ADMIN') {
            return <Navigate to="/admin/dashboard" replace />;
        }

        if (user.role === 'USER') {
            return <Navigate to="/user/dashboard" replace />;
        }

        return <Navigate to="/login" replace />;
    }

    return children;
}

export default ProtectedRoute;
