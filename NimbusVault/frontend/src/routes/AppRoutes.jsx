
import { BrowserRouter, Routes, Route, Navigate } from 'react-router-dom';

import RegisterPage from '../pages/RegisterPage';
import LoginPage from '../pages/LoginPage';
import ForgotPasswordPage from '../pages/ForgotPasswordPage';
import ResetPasswordPage from '../pages/ResetPasswordPage.jsx';

import UserDashboard from '../pages/UserDashboard';
import AdminDashboard from '../pages/AdminDashboard';
import MyFiles from '../pages/MyFiles';
import SharedWithMe from '../pages/SharedWithMe';

import ProtectedRoute from './ProtectedRoute';
import Trash from '../pages/Trash';

function AppRoutes() {

    return (
        <BrowserRouter>

            <Routes>

                {/* DEFAULT */}
                <Route
                    path="/"
                    element={<Navigate to="/register" replace />}
                />

                {/* PUBLIC ROUTES */}
                <Route path="/register" element={<RegisterPage />} />
                <Route path="/login" element={<LoginPage />} />

                <Route
                    path="/forgot-password"
                    element={<ForgotPasswordPage />}
                />

                <Route
                    path="/reset-password"
                    element={<ResetPasswordPage />}
                />

                {/* USER DASHBOARD */}
                <Route
                    path="/user/dashboard"
                    element={
                        <ProtectedRoute allowedRoles={['USER']}>
                            <UserDashboard />
                        </ProtectedRoute>
                    }
                />

                {/* ADMIN DASHBOARD */}
                <Route
                    path="/admin/dashboard"
                    element={
                        <ProtectedRoute allowedRoles={['ADMIN']}>
                            <AdminDashboard />
                        </ProtectedRoute>
                    }
                />

                {/* USER FILES */}
                <Route
                    path="/user/files"
                    element={
                        <ProtectedRoute allowedRoles={['USER']}>
                            <MyFiles />
                        </ProtectedRoute>
                    }
                />

                {/* UNKNOWN ROUTES */}
                <Route
                    path="*"
                    element={<Navigate to="/login" replace />}
                />
                {/* USER TRASH */}
<Route
    path="/user/trash"
    element={
        <ProtectedRoute allowedRoles={['USER']}>
            <Trash />
        </ProtectedRoute>
    }
/>
                <Route
    path="/user/shared-with-me"
    element={
        <ProtectedRoute allowedRoles={['USER']}>
            <SharedWithMe />
        </ProtectedRoute>
    }
/>

            </Routes>

        </BrowserRouter>
    );
}

export default AppRoutes;
