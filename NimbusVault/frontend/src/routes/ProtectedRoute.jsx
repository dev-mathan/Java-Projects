
import { Navigate, useLocation } from 'react-router-dom';

function ProtectedRoute({ allowedRoles = [], children }) {
    const location = useLocation();

    const accessToken = localStorage.getItem('accessToken');
    const storedUser = localStorage.getItem('user');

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
