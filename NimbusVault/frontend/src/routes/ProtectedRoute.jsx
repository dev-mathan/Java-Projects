
import { Navigate } from 'react-router-dom';

function ProtectedRoute({ allowedRoles, children }) {

    const accessToken = sessionStorage.getItem('accessToken');
    const storedUser = sessionStorage.getItem('user');

    // Check whether the user is logged in
    if (!accessToken || !storedUser) {
        return <Navigate to="/login" replace />;
    }

    let user;

    try {
        user = JSON.parse(storedUser);
    } catch {
        sessionStorage.clear();
        return <Navigate to="/login" replace />;
    }

    // Check the user's role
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
