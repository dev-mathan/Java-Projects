
import { BrowserRouter, Routes, Route, Navigate } from 'react-router-dom';

import RegisterPage from '../pages/RegisterPage';
import LoginPage from '../pages/LoginPage';
import ForgotPasswordPage from '../pages/ForgotPasswordPage';
import ResetPasswordPage from '../pages/ResetPasswordPage.jsx';

import UserDashboard from '../pages/UserDashboard';
import AdminDashboard from '../pages/AdminDashboard';
import MyFiles from '../pages/MyFiles';

function AppRoutes() {
    return (
        <BrowserRouter>
            <Routes>
                <Route
                    path="/"
                    element={<Navigate to="/register" replace />}
                />

                <Route
                    path="/register"
                    element={<RegisterPage />}
                />

                <Route
                    path="/login"
                    element={<LoginPage />}
                />

                {/* FORGOT PASSWORD */}
                <Route
                    path="/forgot-password"
                    element={<ForgotPasswordPage />}
                />

                {/* RESET PASSWORD */}
                <Route
                    path="/reset-password"
                    element={<ResetPasswordPage />}
                />

                {/* USER DASHBOARD */}
                <Route
                    path="/user/dashboard"
                    element={<UserDashboard />}
                />

                {/* ADMIN DASHBOARD */}
                <Route
                    path="/admin/dashboard"
                    element={<AdminDashboard />}
                />

                {/* UNKNOWN ROUTES */}
                <Route
                    path="*"
                    element={<Navigate to="/login" replace />}
                />
                <Route
    path="/user/files"
    element={<MyFiles />}
/>

            </Routes>
        </BrowserRouter>
    );
}

export default AppRoutes;
