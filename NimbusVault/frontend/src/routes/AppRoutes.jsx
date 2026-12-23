
import { BrowserRouter, Routes, Route, Navigate } from 'react-router-dom';

import RegisterPage from '../pages/RegisterPage';
import LoginPage from '../pages/LoginPage';
import ForgotPasswordPage from '../pages/ForgotPasswordPage';
import ResetPasswordPage from '../pages/ResetPasswordPage.jsx';

import UserDashboard from '../pages/UserDashboard';
import AdminDashboard from '../pages/AdminDashboard';
import MyFiles from '../pages/MyFiles';
import SharedWithMe from '../pages/SharedWithMe';
import Trash from '../pages/Trash';

import AdminUsers from '../pages/AdminUsers';
import AdminStorage from '../pages/AdminStorage';

import ProtectedRoute from './ProtectedRoute';
import AdminActivityLogs from '../pages/AdminActivityLogs';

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

                {/* USER FILES */}
                <Route
                    path="/user/files"
                    element={
                        <ProtectedRoute allowedRoles={['USER']}>
                            <MyFiles />
                        </ProtectedRoute>
                    }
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

                {/* SHARED FILES */}
                <Route
                    path="/user/shared-with-me"
                    element={
                        <ProtectedRoute allowedRoles={['USER']}>
                            <SharedWithMe />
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

                {/* ADMIN USERS */}
                <Route
                    path="/admin/users"
                    element={
                        <ProtectedRoute allowedRoles={['ADMIN']}>
                            <AdminUsers />
                        </ProtectedRoute>
                    }
                />

                {/* ADMIN STORAGE */}
                <Route
                    path="/admin/storage"
                    element={
                        <ProtectedRoute allowedRoles={['ADMIN']}>
                            <AdminStorage />
                        </ProtectedRoute>
                    }
                />

                {/* UNKNOWN ROUTES */}
                <Route
                    path="*"
                    element={<Navigate to="/login" replace />}
                />

                <Route
    path="/admin/activity-logs"
    element={
        <ProtectedRoute allowedRoles={['ADMIN']}>
            <AdminActivityLogs />
        </ProtectedRoute>
    }
/>

            </Routes>
        </BrowserRouter>
    );
}

export default AppRoutes;
