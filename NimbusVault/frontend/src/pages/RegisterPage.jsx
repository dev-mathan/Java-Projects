
import { useEffect, useRef, useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { Eye, EyeOff } from 'lucide-react';
import './RegisterPage.css';

const API_BASE_URL =
    import.meta.env.VITE_API_BASE_URL || 'http://localhost:8080/api/v1';

function RegisterPage() {
    const navigate = useNavigate();
    const googleButtonRef = useRef(null);

    const [showPassword, setShowPassword] = useState(false);
    const [showConfirmPassword, setShowConfirmPassword] = useState(false);

    const [username, setUsername] = useState('');
    const [email, setEmail] = useState('');
    const [mobileNumber, setMobileNumber] = useState('');
    const [password, setPassword] = useState('');
    const [confirmPassword, setConfirmPassword] = useState('');

    const [errors, setErrors] = useState({});
    const [loading, setLoading] = useState(false);

    function validateForm() {
        const newErrors = {};

        if (!username.trim()) {
            newErrors.username = 'Please enter your username.';
        }

        const emailPattern = /^[^\s@]+@[^\s@]+\.[^\s@]{2,}$/;

        if (!email.trim()) {
            newErrors.email = 'Please enter your email address.';
        } else if (!emailPattern.test(email.trim())) {
            newErrors.email = 'Please enter a valid email address.';
        }

        const mobilePattern = /^[6-9][0-9]{9}$/;

        if (!mobileNumber.trim()) {
            newErrors.mobileNumber = 'Please enter your mobile number.';
        } else if (!mobilePattern.test(mobileNumber.trim())) {
            newErrors.mobileNumber =
                'Enter a valid 10-digit Indian mobile number.';
        }

        if (!password) {
            newErrors.password = 'Please enter your password.';
        } else if (password.length < 8) {
            newErrors.password = 'Minimum 8 characters required.';
        } else if (!/[A-Z]/.test(password)) {
            newErrors.password = 'Include at least one uppercase letter.';
        } else if (!/[a-z]/.test(password)) {
            newErrors.password = 'Include at least one lowercase letter.';
        } else if (!/[0-9]/.test(password)) {
            newErrors.password = 'Include at least one number.';
        } else if (!/[^A-Za-z0-9]/.test(password)) {
            newErrors.password = 'Include at least one special character.';
        }

        if (!confirmPassword) {
            newErrors.confirmPassword = 'Please confirm your password.';
        } else if (password !== confirmPassword) {
            newErrors.confirmPassword = 'Passwords do not match.';
        }

        setErrors(newErrors);
        return Object.keys(newErrors).length === 0;
    }

    async function readResponse(response) {
        const text = await response.text();

        if (!text) return {};

        try {
            return JSON.parse(text);
        } catch {
            return { message: text };
        }
    }

    // EMAIL AND PASSWORD REGISTRATION
    async function handleRegister(event) {
        event.preventDefault();

        if (!validateForm()) return;

        try {
            setLoading(true);
            setErrors({});

            const response = await fetch(
                `${API_BASE_URL}/auth/register`,
                {
                    method: 'POST',
                    headers: {
                        'Content-Type': 'application/json'
                    },
                    body: JSON.stringify({
                        name: username.trim(),
                        email: email.trim(),
                        mobileNumber: mobileNumber.trim(),
                        password
                    })
                }
            );

            const data = await readResponse(response);

            if (!response.ok) {
                throw new Error(
                    data.message ||
                    data.error ||
                    'Registration failed. Please try again.'
                );
            }

            navigate('/login', {
                state: {
                    email: email.trim(),
                    message: data.message ||
                        'Account created successfully. Please log in.'
                }
            });

        } catch (error) {
            setErrors({
                form: error.message ||
                    'Unable to register. Please try again.'
            });
        } finally {
            setLoading(false);
        }
    }

    // GOOGLE SIGN-IN AND REGISTRATION
    async function handleGoogleLogin(response) {
        try {
            setLoading(true);
            setErrors({});

            if (!response?.credential) {
                throw new Error('Google ID token was not received.');
            }

            const result = await fetch(
                `${API_BASE_URL}/auth/google`,
                {
                    method: 'POST',
                    headers: {
                        'Content-Type': 'application/json'
                    },
                    body: JSON.stringify({
                        idToken: response.credential
                    })
                }
            );

            const data = await readResponse(result);

            if (!result.ok) {
                throw new Error(
                    data.message ||
                    data.error ||
                    'Google authentication failed.'
                );
            }

            if (!data.accessToken || !data.refreshToken) {
                throw new Error(
                    'Authentication tokens were not received.'
                );
            }

            // Store tokens in the current browser tab.
            sessionStorage.setItem('accessToken', data.accessToken);
            sessionStorage.setItem('refreshToken', data.refreshToken);

            try {
                const profileResponse = await fetch(
                    `${API_BASE_URL}/users/me`,
                    {
                        method: 'GET',
                        headers: {
                            Authorization: `Bearer ${data.accessToken}`,
                            'Content-Type': 'application/json'
                        }
                    }
                );

                const user = await readResponse(profileResponse);

                if (!profileResponse.ok) {
                    throw new Error(
                        user.message || 'Unable to fetch user profile.'
                    );
                }

                if (!user.role) {
                    throw new Error('User role was not found.');
                }

                // Store profile in the current tab.
                sessionStorage.setItem('user', JSON.stringify(user));

                if (user.role === 'ADMIN') {
                    navigate('/admin/dashboard', { replace: true });
                } else if (user.role === 'USER') {
                    navigate('/user/dashboard', { replace: true });
                } else {
                    throw new Error('Invalid user role.');
                }

            } catch (error) {
                sessionStorage.removeItem('accessToken');
                sessionStorage.removeItem('refreshToken');
                sessionStorage.removeItem('user');

                throw error;
            }

        } catch (error) {
            console.error('Google authentication error:', error);

            setErrors({
                form: error.message ||
                    'Google authentication failed. Please try again.'
            });
        } finally {
            setLoading(false);
        }
    }

    // INITIALIZE GOOGLE IDENTITY SERVICES
    useEffect(() => {
        let interval;

        function initializeGoogleSignIn() {
            if (!window.google || !googleButtonRef.current) {
                return false;
            }

            const clientId = import.meta.env.VITE_GOOGLE_CLIENT_ID;

            if (!clientId) {
                setErrors({
                    form: 'Google Client ID is not configured.'
                });
                return false;
            }

            googleButtonRef.current.innerHTML = '';

            window.google.accounts.id.initialize({
                client_id: clientId,
                callback: handleGoogleLogin
            });

            window.google.accounts.id.renderButton(
                googleButtonRef.current,
                {
                    theme: 'outline',
                    size: 'large',
                    text: 'continue_with',
                    shape: 'rectangular',
                    width: 280,
                    logo_alignment: 'center'
                }
            );

            return true;
        }

        interval = setInterval(() => {
            if (initializeGoogleSignIn()) {
                clearInterval(interval);
            }
        }, 200);

        return () => clearInterval(interval);
    }, []);

    return (
        <main className="register-page">
            <div className="register-card">

                <section className="register-left">
                    <div className="visual-area">
                        <div className="network network-one"></div>
                        <div className="network network-two"></div>
                        <div className="network network-three"></div>

                        <div className="orbit-node node-one">✦</div>
                        <div className="orbit-node node-two">A</div>
                        <div className="orbit-node node-three">⌘</div>
                        <div className="orbit-node node-four">✧</div>
                        <div className="orbit-node node-five">⚙</div>
                        <div className="orbit-node node-six">◆</div>

                        <div className="main-logo">◇</div>
                    </div>

                    <div className="slide-indicators">
                        <span className="active"></span>
                        <span></span>
                        <span></span>
                    </div>

                    <div className="promo-content">
                        <h2>
                            Your Files. Securely Stored. Always Accessible.
                        </h2>
                        <p>
                            Store, manage, and share your files effortlessly
                            with NimbusVault. Access your important documents
                            anytime, anywhere.
                        </p>
                    </div>
                </section>

                <section className="register-right">
                    <div className="register-form-container">

                        <h2>Register</h2>

                        <p className="register-subtitle">
                            Explore NimbusVault and manage your files securely.
                        </p>

                        <form
                            className="register-form"
                            onSubmit={handleRegister}
                            noValidate
                        >
                            <div className="register-field">
                                <label htmlFor="register-username">
                                    Username
                                </label>
                                <input
                                    id="register-username"
                                    type="text"
                                    placeholder="Enter your username"
                                    value={username}
                                    onChange={e => {
                                        setUsername(e.target.value);
                                        setErrors(prev => ({
                                            ...prev,
                                            username: '',
                                            form: ''
                                        }));
                                    }}
                                    autoComplete="name"
                                />
                                {errors.username && (
                                    <small className="register-error">
                                        {errors.username}
                                    </small>
                                )}
                            </div>

                            <div className="register-field">
                                <label htmlFor="register-email">Email</label>
                                <input
                                    id="register-email"
                                    type="email"
                                    placeholder="Enter your email"
                                    value={email}
                                    onChange={e => {
                                        setEmail(e.target.value);
                                        setErrors(prev => ({
                                            ...prev,
                                            email: '',
                                            form: ''
                                        }));
                                    }}
                                    autoComplete="email"
                                />
                                {errors.email && (
                                    <small className="register-error">
                                        {errors.email}
                                    </small>
                                )}
                            </div>

                            <div className="register-field">
                                <label htmlFor="register-mobile">
                                    Mobile number
                                </label>
                                <input
                                    id="register-mobile"
                                    type="tel"
                                    placeholder="Enter 10-digit mobile number"
                                    value={mobileNumber}
                                    maxLength={10}
                                    onChange={e => {
                                        setMobileNumber(
                                            e.target.value.replace(/\D/g, '')
                                        );
                                        setErrors(prev => ({
                                            ...prev,
                                            mobileNumber: '',
                                            form: ''
                                        }));
                                    }}
                                    autoComplete="tel-national"
                                    inputMode="numeric"
                                />
                                {errors.mobileNumber && (
                                    <small className="register-error">
                                        {errors.mobileNumber}
                                    </small>
                                )}
                            </div>

                            <div className="register-field">
                                <label htmlFor="register-password">
                                    Password
                                </label>

                                <div className="password-wrapper">
                                    <input
                                        id="register-password"
                                        type={showPassword ? 'text' : 'password'}
                                        placeholder="Enter your password"
                                        value={password}
                                        onChange={e => {
                                            setPassword(e.target.value);
                                            setErrors(prev => ({
                                                ...prev,
                                                password: '',
                                                confirmPassword: '',
                                                form: ''
                                            }));
                                        }}
                                        autoComplete="new-password"
                                    />

                                    <button
                                        type="button"
                                        className="toggle-password"
                                        onClick={() =>
                                            setShowPassword(prev => !prev)
                                        }
                                    >
                                        {showPassword
                                            ? <EyeOff size={19} />
                                            : <Eye size={19} />}
                                    </button>
                                </div>

                                {errors.password && (
                                    <small className="register-error">
                                        {errors.password}
                                    </small>
                                )}
                            </div>

                            <div className="register-field">
                                <label htmlFor="confirm-password">
                                    Confirm password
                                </label>

                                <div className="password-wrapper">
                                    <input
                                        id="confirm-password"
                                        type={
                                            showConfirmPassword
                                                ? 'text'
                                                : 'password'
                                        }
                                        placeholder="Confirm your password"
                                        value={confirmPassword}
                                        onChange={e => {
                                            setConfirmPassword(e.target.value);
                                            setErrors(prev => ({
                                                ...prev,
                                                confirmPassword: '',
                                                form: ''
                                            }));
                                        }}
                                        autoComplete="new-password"
                                    />

                                    <button
                                        type="button"
                                        className="toggle-password"
                                        onClick={() =>
                                            setShowConfirmPassword(prev => !prev)
                                        }
                                    >
                                        {showConfirmPassword
                                            ? <EyeOff size={19} />
                                            : <Eye size={19} />}
                                    </button>
                                </div>

                                {errors.confirmPassword && (
                                    <small className="register-error">
                                        {errors.confirmPassword}
                                    </small>
                                )}
                            </div>

                            {errors.form && (
                                <small
                                    className="register-error form-error"
                                    role="alert"
                                >
                                    {errors.form}
                                </small>
                            )}

                            <button
                                type="submit"
                                className="register-button"
                                disabled={loading}
                            >
                                {loading ? 'Creating account...' : 'Register now'}
                            </button>
                        </form>

                        <div className="register-divider">
                            <span>or continue with</span>
                        </div>

                        <div
                            className="google-register-btn"
                            ref={googleButtonRef}
                        ></div>

                        <p className="login-text">
                            Already have an account?
                            <Link to="/login"> Log in</Link>
                        </p>

                    </div>
                </section>
            </div>
        </main>
    );
}

export default RegisterPage;
