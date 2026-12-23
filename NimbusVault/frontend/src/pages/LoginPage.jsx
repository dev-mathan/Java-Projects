
import { useState } from 'react';
import { Link, useLocation, useNavigate } from 'react-router-dom';
import { Eye, EyeOff } from 'lucide-react';
import './LoginPage.css';

function LoginPage() {

    const navigate = useNavigate();
    const location = useLocation();

    const [email, setEmail] = useState('');
    const [password, setPassword] = useState('');

    const [showPassword, setShowPassword] = useState(false);
    const [isLoading, setIsLoading] = useState(false);

    const [errors, setErrors] = useState({});
    const [message, setMessage] = useState('');

    // READ API RESPONSE SAFELY
    async function readResponse(result) {

        const responseText = await result.text();

        if (!responseText) {
            return {};
        }

        try {
            return JSON.parse(responseText);
        } catch {
            return { message: responseText };
        }
    }

    // VALIDATE LOGIN FORM
    function validateForm() {

        const newErrors = {};

        if (!email.trim()) {
            newErrors.email = 'Please enter your email address.';
        } else {

            const emailPattern = /^[^\s@]+@[^\s@]+\.[^\s@]+$/;

            if (!emailPattern.test(email.trim())) {
                newErrors.email = 'Please enter a valid email address.';
            }
        }

        if (!password) {
            newErrors.password = 'Please enter your password.';
        }

        setErrors(newErrors);

        return Object.keys(newErrors).length === 0;
    }

    // FETCH LOGGED-IN USER PROFILE
    async function fetchUserProfile(accessToken) {

        const result = await fetch(
            'http://localhost:8080/api/v1/users/me',
            {
                method: 'GET',
                headers: {
                    'Authorization': `Bearer ${accessToken}`,
                    'Content-Type': 'application/json'
                }
            }
        );

        const data = await readResponse(result);

        if (!result.ok) {
            throw new Error(
                data.message || 'Unable to fetch user profile.'
            );
        }

        if (!data.role) {
            throw new Error('User role was not found.');
        }

        // STORE USER DATA IN CURRENT TAB
        sessionStorage.setItem('user', JSON.stringify(data));

        // GET ORIGINAL REQUESTED URL
        const from = location.state?.from;

        const requestedPath = from?.pathname || '';

        const requestedDestination =
            requestedPath +
            (from?.search || '') +
            (from?.hash || '');

        // REDIRECT BASED ON USER ROLE
        if (data.role === 'ADMIN') {

            navigate(
                requestedPath.startsWith('/admin/')
                    ? requestedDestination
                    : '/admin/dashboard',
                { replace: true }
            );

        } else if (data.role === 'USER') {

            navigate(
                requestedPath.startsWith('/user/')
                    ? requestedDestination
                    : '/user/dashboard',
                { replace: true }
            );

        } else {

            throw new Error('Invalid user role.');
        }
    }

    // COMPLETE LOGIN
    async function completeLogin(data) {

        if (!data.accessToken || !data.refreshToken) {
            throw new Error(
                'Authentication tokens were not received.'
            );
        }

        // STORE TOKENS IN CURRENT TAB ONLY
        sessionStorage.setItem('accessToken', data.accessToken);
        sessionStorage.setItem('refreshToken', data.refreshToken);

        try {

            await fetchUserProfile(data.accessToken);

        } catch (error) {

            sessionStorage.removeItem('accessToken');
            sessionStorage.removeItem('refreshToken');
            sessionStorage.removeItem('user');

            throw error;
        }
    }

    // EMAIL FIELD CHANGE
    function handleEmailChange(event) {

        setEmail(event.target.value);

        setErrors(previous => ({
            ...previous,
            email: '',
            password: ''
        }));

        setMessage('');
    }

    // PASSWORD FIELD CHANGE
    function handlePasswordChange(event) {

        setPassword(event.target.value);

        setErrors(previous => ({
            ...previous,
            password: ''
        }));

        setMessage('');
    }

    // LOGIN USING EMAIL AND PASSWORD
    async function handleLogin(event) {

        event.preventDefault();

        setErrors({});
        setMessage('');

        if (!validateForm()) {
            return;
        }

        setIsLoading(true);

        try {

            const result = await fetch(
                'http://localhost:8080/api/v1/auth/login',
                {
                    method: 'POST',
                    headers: {
                        'Content-Type': 'application/json'
                    },
                    body: JSON.stringify({
                        email: email.trim(),
                        password: password
                    })
                }
            );

            const data = await readResponse(result);

            // INVALID EMAIL OR PASSWORD
            if (result.status === 401) {

                setErrors({
                    password: 'Invalid email or password. Please try again.'
                });

                return;
            }

            // OTHER BACKEND ERRORS
            if (!result.ok) {

                throw new Error(
                    data.message || 'Login failed. Please try again.'
                );
            }

            // LOGIN SUCCESS
            await completeLogin(data);

        } catch (error) {

            if (error instanceof TypeError) {

                setMessage(
                    'Unable to connect to server. Please try again.'
                );

            } else {

                setMessage(
                    error.message || 'Something went wrong. Please try again.'
                );
            }

        } finally {

            setIsLoading(false);
        }
    }

    return (

        <main className="login-page">

            <div className="login-card">

                {/* LEFT SECTION */}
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
                            anytime, anywhere, with secure cloud storage.
                        </p>

                    </div>

                    <div className="login-footer">
                        Your files. Your security. Your cloud.
                    </div>

                </section>

                {/* RIGHT SECTION */}
                <section className="login-right">

                    <div className="login-form-container">

                        <h1>Welcome Back!</h1>

                        <p className="login-subtitle">
                            Sign in to access your NimbusVault account.
                        </p>

                        {/* LOGIN FORM */}
                        <form
                            className="login-form"
                            onSubmit={handleLogin}
                            noValidate
                        >

                            {/* EMAIL FIELD */}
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
                                    className={
                                        errors.email ? 'input-error' : ''
                                    }
                                    aria-invalid={Boolean(errors.email)}
                                    aria-describedby={
                                        errors.email
                                            ? 'login-email-error'
                                            : undefined
                                    }
                                />

                                {errors.email && (
                                    <p
                                        className="field-error"
                                        id="login-email-error"
                                    >
                                        {errors.email}
                                    </p>
                                )}

                            </div>

                            {/* PASSWORD FIELD */}
                            <div className="login-field">

                                <label htmlFor="login-password">
                                    Password
                                </label>

                                <div
                                    className={`password-wrapper ${
                                        errors.password ? 'input-error' : ''
                                    }`}
                                >

                                    <input
                                        id="login-password"
                                        type={
                                            showPassword ? 'text' : 'password'
                                        }
                                        placeholder="Enter your password"
                                        value={password}
                                        onChange={handlePasswordChange}
                                        autoComplete="current-password"
                                        className={
                                            errors.password ? 'input-error' : ''
                                        }
                                        aria-invalid={Boolean(errors.password)}
                                        aria-describedby={
                                            errors.password
                                                ? 'login-password-error'
                                                : undefined
                                        }
                                    />

                                    <button
                                        type="button"
                                        className="toggle-password"
                                        onClick={() =>
                                            setShowPassword(!showPassword)
                                        }
                                        aria-label={
                                            showPassword
                                                ? 'Hide password'
                                                : 'Show password'
                                        }
                                    >

                                        {showPassword
                                            ? <EyeOff size={19} />
                                            : <Eye size={19} />}

                                    </button>

                                </div>

                                {/* PASSWORD ERROR */}
                                {errors.password && (
                                    <p
                                        className="field-error"
                                        id="login-password-error"
                                        role="alert"
                                    >
                                        {errors.password}
                                    </p>
                                )}

                            </div>

                            {/* FORGOT PASSWORD */}
                            <div className="forgot-password">

                                <Link to="/forgot-password">
                                    Forgot password?
                                </Link>

                            </div>

                            {/* LOGIN BUTTON */}
                            <button
                                type="submit"
                                className="login-button"
                                disabled={isLoading}
                            >

                                {isLoading
                                    ? 'Please wait...'
                                    : 'Sign in'}

                            </button>

                        </form>

                        {/* GENERAL SERVER / NETWORK ERROR */}
                        {message && (
                            <p
                                className="login-message"
                                role="alert"
                                aria-live="assertive"
                            >
                                {message}
                            </p>
                        )}

                        {/* REGISTER LINK */}
                        <p className="register-text">

                            Don't have an account?

                            <Link to="/register">
                                {' '}Create account
                            </Link>

                        </p>

                    </div>

                </section>

            </div>

        </main>
    );
}

export default LoginPage;
