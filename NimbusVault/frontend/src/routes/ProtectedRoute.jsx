
import { Navigate, useLocation } from 'react-router-dom';

function ProtectedRoute({ allowedRoles = [], children }) {

    const location = useLocation();

    // Get authentication data
    const accessToken = localStorage.getItem('accessToken');
    const storedUser = localStorage.getItem('user');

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

        // Check that the stored user has a valid role
        if (!user || !['USER', 'ADMIN'].includes(user.role)) {
            throw new Error('Invalid user data');
        }

    } catch (error) {

        // Remove only authentication-related data
        localStorage.removeItem('accessToken');
        localStorage.removeItem('refreshToken');
        localStorage.removeItem('user');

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
