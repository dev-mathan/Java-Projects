
import { useEffect, useRef, useState } from 'react';
import { Link } from 'react-router-dom';
import { Eye, EyeOff } from 'lucide-react';
import './LoginPage.css';

function LoginPage() {

    const googleButtonRef = useRef(null);

    const [message, setMessage] = useState('');
    const [email, setEmail] = useState('');
    const [password, setPassword] = useState('');

    // SHOW / HIDE PASSWORD
    const [showPassword, setShowPassword] = useState(false);

    // NORMAL EMAIL AND PASSWORD LOGIN
    async function handleLogin(event) {

        event.preventDefault();

        setMessage('Logging in...');

        try {

            const result = await fetch(
                'http://localhost:8080/api/v1/auth/login',
                {
                    method: 'POST',
                    headers: {
                        'Content-Type': 'application/json'
                    },
                    body: JSON.stringify({
                        email: email,
                        password: password
                    })
                }
            );

            const data = await result.json();

            if (!result.ok) {
                throw new Error(data.message || 'Login failed');
            }

            sessionStorage.setItem('accessToken', data.accessToken);
            sessionStorage.setItem('refreshToken', data.refreshToken);

            setMessage('Login successful!');

        } catch (error) {

            setMessage(error.message);

        }
    }

    // GOOGLE LOGIN
    async function handleGoogleLogin(response) {

        setMessage('Logging in...');

        try {

            const result = await fetch(
                'http://localhost:8080/api/v1/auth/google',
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

            const data = await result.json();

            if (!result.ok) {
                throw new Error(data.message || 'Google login failed');
            }

            sessionStorage.setItem('accessToken', data.accessToken);
            sessionStorage.setItem('refreshToken', data.refreshToken);

            setMessage('Google login successful!');

        } catch (error) {

            setMessage(error.message);

        }
    }

    // INITIALIZE GOOGLE SIGN-IN
    useEffect(() => {

        const initializeGoogleSignIn = () => {

            if (!window.google || !googleButtonRef.current) {
                return;
            }

            window.google.accounts.id.initialize({
                client_id: '276867392818-lke1em4n7ve21kiv9mfm5ip76hbrvhak.apps.googleusercontent.com',
                callback: handleGoogleLogin
            });

            window.google.accounts.id.renderButton(
                googleButtonRef.current,
                {
                    theme: 'outline',
                    size: 'large',
                    text: 'signin_with',
                    shape: 'rectangular',
                    width: 250,
                    logo_alignment: 'center'
                }
            );
        };

        const interval = setInterval(() => {

            if (window.google) {

                clearInterval(interval);
                initializeGoogleSignIn();

            }

        }, 200);

        return () => clearInterval(interval);

    }, []);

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
                                    onChange={(event) =>
                                        setEmail(event.target.value)
                                    }
                                    required
                                />

                            </div>

                            {/* PASSWORD FIELD */}
                            <div className="login-field">

                                <label htmlFor="login-password">
                                    Password
                                </label>

                                <div className="password-wrapper">

                                    <input
                                        id="login-password"
                                        type={
                                            showPassword ? 'text' : 'password'
                                        }
                                        placeholder="Enter your password"
                                        value={password}
                                        onChange={(event) =>
                                            setPassword(event.target.value)
                                        }
                                        required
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

                            </div>

                            {/* FORGOT PASSWORD */}
                            <div className="forgot-password">

                                <Link to="/forgot-password">
                                    Forgot password?
                                </Link>

                            </div>

                            <button
                                type="submit"
                                className="login-button"
                            >
                                Sign in
                            </button>

                        </form>

                        {/* GOOGLE DIVIDER */}
                        <div className="login-divider">
                            <span>or continue with</span>
                        </div>

                        {/* GOOGLE SIGN-IN BUTTON */}
                        <div
                            className="google-login-button"
                            ref={googleButtonRef}
                        ></div>

                        {/* LOGIN MESSAGE */}
                        {message && (
                            <p className="login-message">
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
