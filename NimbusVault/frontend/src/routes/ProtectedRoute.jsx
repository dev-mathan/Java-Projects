
import { Navigate, useLocation } from 'react-router-dom';

function ProtectedRoute({ allowedRoles = [], children }) {

    const location = useLocation();

    // Get authentication data for the current tab
    const accessToken = sessionStorage.getItem('accessToken');
    const storedUser = sessionStorage.getItem('user');

    // Check login status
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

    // Validate stored user data
    try {
        user = JSON.parse(storedUser);

        if (!user || !['USER', 'ADMIN'].includes(user.role)) {
            throw new Error('Invalid user data');
        }

    } catch (error) {

        // Clear authentication data for this tab only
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

    // Check user role
    if (!allowedRoles.includes(user.role)) {

        if (user.role === 'ADMIN') {
            return <Navigate to="/admin/dashboard" replace />;
        }

        if (user.role === 'USER') {
            return <Navigate to="/user/dashboard" replace />;
        }

        return <Navigate to="/login" replace />;
    }

    // Authorized user
    return children;
}

export default ProtectedRoute;
