
import { useState } from 'react';
import { Link, useLocation, useNavigate } from 'react-router-dom';
import { Eye, EyeOff } from 'lucide-react';
import './LoginPage.css';

const API_BASE_URL =
    import.meta.env.VITE_API_BASE_URL || 'http://localhost:8080/api/v1';

function LoginPage() {
    const navigate = useNavigate();
    const location = useLocation();

    const [email, setEmail] = useState(location.state?.email || '');
    const [password, setPassword] = useState('');
    const [showPassword, setShowPassword] = useState(false);
    const [isLoading, setIsLoading] = useState(false);
    const [errors, setErrors] = useState({});
    const [message, setMessage] = useState(
        location.state?.message || ''
    );

    async function readResponse(response) {
        const responseText = await response.text();

        if (!responseText) return {};

        try {
            return JSON.parse(responseText);
        } catch {
            return { message: responseText };
        }
    }

    function validateForm() {
        const newErrors = {};

        if (!email.trim()) {
            newErrors.email = 'Please enter your email address.';
        } else if (!/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(email.trim())) {
            newErrors.email = 'Please enter a valid email address.';
        }

        if (!password) {
            newErrors.password = 'Please enter your password.';
        }

        setErrors(newErrors);
        return Object.keys(newErrors).length === 0;
    }

    async function completeLogin(data) {
        if (!data.accessToken || !data.refreshToken) {
            throw new Error('Authentication tokens were not received.');
        }

        // Store authentication tokens in the current browser tab.
        sessionStorage.setItem('accessToken', data.accessToken);
        sessionStorage.setItem('refreshToken', data.refreshToken);

        try {
            const response = await fetch(
                `${API_BASE_URL}/users/me`,
                {
                    method: 'GET',
                    headers: {
                        Authorization: `Bearer ${data.accessToken}`,
                        'Content-Type': 'application/json'
                    }
                }
            );

            const user = await readResponse(response);

            if (!response.ok) {
                throw new Error(
                    user.message || 'Unable to fetch user profile.'
                );
            }

            if (!user.role) {
                throw new Error('User role was not found.');
            }

            // Store profile separately for this tab.
            sessionStorage.setItem('user', JSON.stringify(user));

            const from = location.state?.from;
            const requestedPath = from?.pathname || '';

            const requestedDestination =
                requestedPath +
                (from?.search || '') +
                (from?.hash || '');

            if (user.role === 'ADMIN') {
                navigate(
                    requestedPath.startsWith('/admin/')
                        ? requestedDestination
                        : '/admin/dashboard',
                    { replace: true }
                );
            } else if (user.role === 'USER') {
                navigate(
                    requestedPath.startsWith('/user/')
                        ? requestedDestination
                        : '/user/dashboard',
                    { replace: true }
                );
            } else {
                throw new Error('Invalid user role.');
            }

        } catch (error) {
            // Clear only this tab's authentication.
            sessionStorage.removeItem('accessToken');
            sessionStorage.removeItem('refreshToken');
            sessionStorage.removeItem('user');

            throw error;
        }
    }

    function handleEmailChange(event) {
        setEmail(event.target.value);

        setErrors(previous => ({
            ...previous,
            email: '',
            password: ''
        }));

        setMessage('');
    }

    function handlePasswordChange(event) {
        setPassword(event.target.value);

        setErrors(previous => ({
            ...previous,
            password: ''
        }));

        setMessage('');
    }

    async function handleLogin(event) {
        event.preventDefault();

        setErrors({});
        setMessage('');

        if (!validateForm()) return;

        setIsLoading(true);

        try {
            const response = await fetch(
                `${API_BASE_URL}/auth/login`,
                {
                    method: 'POST',
                    headers: {
                        'Content-Type': 'application/json'
                    },
                    body: JSON.stringify({
                        email: email.trim(),
                        password
                    })
                }
            );

            const data = await readResponse(response);

            if (response.status === 401) {
                setErrors({
                    password: 'Invalid email or password. Please try again.'
                });
                return;
            }

            if (!response.ok) {
                throw new Error(
                    data.message || 'Login failed. Please try again.'
                );
            }

            await completeLogin(data);

        } catch (error) {
            setMessage(
                error instanceof TypeError
                    ? 'Unable to connect to server. Please try again.'
                    : error.message || 'Something went wrong.'
            );
        } finally {
            setIsLoading(false);
        }
    }

    return (
        <main className="login-page">
            <div className="login-card">

                <section className="login-left">
                    <div className="login-brand">
                        <span className="brand-icon">◇</span>
                        <h2>NimbusVault</h2>
                    </div>

                    <div className="login-promo">
                        <h1>
                            Your Files. Securely Stored. Always Accessible.
                        </h1>

                        <p>
                            Store, manage, and share your files effortlessly
                            with NimbusVault. Access your important documents
                            anytime, anywhere.
                        </p>
                    </div>

                    <div className="login-footer">
                        Your files. Your security. Your cloud.
                    </div>
                </section>

                <section className="login-right">
                    <div className="login-form-container">

                        <h1>Welcome Back!</h1>

                        <p className="login-subtitle">
                            Sign in to access your NimbusVault account.
                        </p>

                        <form
                            className="login-form"
                            onSubmit={handleLogin}
                            noValidate
                        >
                            <div className="login-field">
                                <label htmlFor="login-email">
                                    Email Address
                                </label>

                                <input
                                    id="login-email"
                                    type="email"
                                    placeholder="Enter your email"
                                    value={email}
                                    onChange={handleEmailChange}
                                    autoComplete="email"
                                    className={errors.email ? 'input-error' : ''}
                                    aria-invalid={Boolean(errors.email)}
                                />

                                {errors.email && (
                                    <p className="field-error">
                                        {errors.email}
                                    </p>
                                )}
                            </div>

                            <div className="login-field">
                                <label htmlFor="login-password">
                                    Password
                                </label>

                                <div className={`password-wrapper ${
                                    errors.password ? 'input-error' : ''
                                }`}>
                                    <input
                                        id="login-password"
                                        type={showPassword ? 'text' : 'password'}
                                        placeholder="Enter your password"
                                        value={password}
                                        onChange={handlePasswordChange}
                                        autoComplete="current-password"
                                        aria-invalid={Boolean(errors.password)}
                                    />

                                    <button
                                        type="button"
                                        className="toggle-password"
                                        onClick={() =>
                                            setShowPassword(previous => !previous)
                                        }
                                        aria-label={
                                            showPassword
                                                ? 'Hide password'
                                                : 'Show password'
                                        }
                                    >
                                        {showPassword
                                            ? <EyeOff size={19} />
                                            : <Eye size={19} />
                                        }
                                    </button>
                                </div>

                                {errors.password && (
                                    <p className="field-error" role="alert">
                                        {errors.password}
                                    </p>
                                )}
                            </div>

                            <div className="forgot-password">
                                <Link to="/forgot-password">
                                    Forgot password?
                                </Link>
                            </div>

                            <button
                                type="submit"
                                className="login-button"
                                disabled={isLoading}
                            >
                                {isLoading ? 'Please wait...' : 'Sign in'}
                            </button>
                        </form>

                        {message && (
                            <p className="login-message" role="alert">
                                {message}
                            </p>
                        )}

                        <p className="register-text">
                            Don't have an account?
                            <Link to="/register"> Create account</Link>
                        </p>

                    </div>
                </section>

            </div>
        </main>
    );
}

export default LoginPage;
