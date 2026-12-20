
import { Navigate, useLocation } from 'react-router-dom';

function ProtectedRoute({ allowedRoles, children }) {

    const location = useLocation();

    // GET AUTHENTICATION DATA
    const accessToken = localStorage.getItem('accessToken');
    const storedUser = localStorage.getItem('user');

    // CHECK LOGIN STATUS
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

    // VALIDATE STORED USER DATA
    try {

        user = JSON.parse(storedUser);

    } catch {

        // REMOVE INVALID AUTHENTICATION DATA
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

    // CHECK USER ROLE
    if (!allowedRoles.includes(user.role)) {

        if (user.role === 'ADMIN') {

            return <Navigate to="/admin/dashboard" replace />;

        }

        if (user.role === 'USER') {

            return <Navigate to="/user/dashboard" replace />;

        }

        return <Navigate to="/login" replace />;

    }

    // AUTHORIZED USER
    return children;

}

export default ProtectedRoute;
