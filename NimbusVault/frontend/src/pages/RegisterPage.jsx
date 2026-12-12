
import { useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { Eye, EyeOff } from 'lucide-react';

function RegisterPage() {

    const navigate = useNavigate();

    const [showPassword, setShowPassword] = useState(false);
    const [showConfirmPassword, setShowConfirmPassword] = useState(false);

    const [username, setUsername] = useState('');
    const [email, setEmail] = useState('');
    const [mobileNumber, setMobileNumber] = useState('');
    const [password, setPassword] = useState('');
    const [confirmPassword, setConfirmPassword] = useState('');

    const [errors, setErrors] = useState({});
    const [loading, setLoading] = useState(false);

    // VALIDATE REGISTRATION FORM
    const validateForm = () => {

        const newErrors = {};

        // USERNAME
        if (!username.trim()) {
            newErrors.username = 'Please enter your username.';
        }

        // EMAIL
        const emailPattern = /^[^\s@]+@[^\s@]+\.[^\s@]{2,}$/;

        if (!email.trim()) {
            newErrors.email = 'Please enter your email address.';
        } else if (!emailPattern.test(email.trim())) {
            newErrors.email = 'Please enter a valid email address.';
        }

        // MOBILE NUMBER
        const mobilePattern = /^[6-9][0-9]{9}$/;

        if (!mobileNumber.trim()) {
            newErrors.mobileNumber = 'Please enter your mobile number.';
        } else if (!mobilePattern.test(mobileNumber.trim())) {
            newErrors.mobileNumber = 'Enter a valid 10-digit Indian mobile number.';
        }

        // PASSWORD
        if (!password) {
            newErrors.password = 'Please enter your password.';
        } else if (password.length < 8) {
            newErrors.password = 'Minimum 8 characters required.';
        } else if (!/[A-Z]/.test(password)) {
            newErrors.password = 'Include at least one uppercase letter (A-Z).';
        } else if (!/[a-z]/.test(password)) {
            newErrors.password = 'Include at least one lowercase letter (a-z).';
        } else if (!/[0-9]/.test(password)) {
            newErrors.password = 'Include at least one number (0-9).';
        } else if (!/[^A-Za-z0-9]/.test(password)) {
            newErrors.password = 'Include at least one special character (!@#$%).';
        }

        // CONFIRM PASSWORD
        if (!confirmPassword) {
            newErrors.confirmPassword = 'Please confirm your password.';
        } else if (password !== confirmPassword) {
            newErrors.confirmPassword = 'Passwords do not match.';
        }

        setErrors(newErrors);

        return Object.keys(newErrors).length === 0;
    };

    // REGISTER FUNCTION
    const handleRegister = async (event) => {

        event.preventDefault();

        if (!validateForm()) {
            return;
        }

        try {

            setLoading(true);
            setErrors({});

            const response = await fetch(
                'http://localhost:8080/api/v1/auth/register',
                {
                    method: 'POST',
                    headers: {
                        'Content-Type': 'application/json'
                    },
                    body: JSON.stringify({
                        name: username.trim(),
                        email: email.trim(),
                        mobileNumber: mobileNumber.trim(),
                        password: password
                    })
                }
            );

            const responseText = await response.text();

            let data = {};

            try {
                data = responseText ? JSON.parse(responseText) : {};
            } catch {
                data = { message: responseText };
            }

            if (!response.ok) {

                const errorMessage =
                    data.message ||
                    data.error ||
                    data.detail ||
                    'Registration failed. Please try again.';

                setErrors({ form: errorMessage });
                return;
            }

            // REGISTRATION SUCCESS
            // Navigate to account verification page
            navigate('/verify-account', {
                state: {
                    email: email.trim(),
                    mobileNumber: mobileNumber.trim(),
                    message: data.message ||
                        'Account created successfully. Please verify your account.'
                }
            });

        } catch (error) {

            console.error('Registration error:', error);

            if (error instanceof TypeError) {
                setErrors({
                    form: 'Unable to connect to NimbusVault. Please try again.'
                });
            } else {
                setErrors({
                    form: error.message || 'Something went wrong.'
                });
            }

        } finally {
            setLoading(false);
        }
    };

    return (
        <main className="register-page">

            <div className="register-card">

                {/* LEFT PROMOTIONAL SECTION */}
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
                            anytime, anywhere, with secure cloud storage.
                        </p>
                    </div>

                </section>

                {/* RIGHT REGISTRATION SECTION */}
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

                            {/* USERNAME */}
                            <div className="register-field">

                                <label htmlFor="register-username">
                                    Username
                                </label>

                                <input
                                    id="register-username"
                                    type="text"
                                    placeholder="Enter your username"
                                    value={username}
                                    onChange={(e) => {
                                        setUsername(e.target.value);
                                        setErrors(prev => ({
                                            ...prev,
                                            username: '',
                                            form: ''
                                        }));
                                    }}
                                    autoComplete="name"
                                    aria-invalid={!!errors.username}
                                    aria-describedby="username-error"
                                />

                                {errors.username && (
                                    <small id="username-error" className="register-error">
                                        {errors.username}
                                    </small>
                                )}

                            </div>

                            {/* EMAIL */}
                            <div className="register-field">

                                <label htmlFor="register-email">
                                    Email
                                </label>

                                <input
                                    id="register-email"
                                    type="email"
                                    placeholder="Enter your email"
                                    value={email}
                                    onChange={(e) => {
                                        setEmail(e.target.value);
                                        setErrors(prev => ({
                                            ...prev,
                                            email: '',
                                            form: ''
                                        }));
                                    }}
                                    autoComplete="email"
                                    aria-invalid={!!errors.email}
                                    aria-describedby="email-error"
                                />

                                {errors.email && (
                                    <small id="email-error" className="register-error">
                                        {errors.email}
                                    </small>
                                )}

                            </div>

                            {/* MOBILE NUMBER */}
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
                                    onChange={(e) => {
                                        const value = e.target.value.replace(/\D/g, '');
                                        setMobileNumber(value);
                                        setErrors(prev => ({
                                            ...prev,
                                            mobileNumber: '',
                                            form: ''
                                        }));
                                    }}
                                    autoComplete="tel-national"
                                    inputMode="numeric"
                                    aria-invalid={!!errors.mobileNumber}
                                    aria-describedby="mobile-error"
                                />

                                {errors.mobileNumber && (
                                    <small id="mobile-error" className="register-error">
                                        {errors.mobileNumber}
                                    </small>
                                )}

                            </div>

                            {/* PASSWORD */}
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
                                        onChange={(e) => {
                                            setPassword(e.target.value);
                                            setErrors(prev => ({
                                                ...prev,
                                                password: '',
                                                confirmPassword: '',
                                                form: ''
                                            }));
                                        }}
                                        autoComplete="new-password"
                                        aria-invalid={!!errors.password}
                                        aria-describedby="password-error"
                                    />

                                    <button
                                        type="button"
                                        className="toggle-password"
                                        onClick={() => setShowPassword(!showPassword)}
                                        aria-label={showPassword ? 'Hide password' : 'Show password'}
                                    >
                                        {showPassword
                                            ? <EyeOff size={19} />
                                            : <Eye size={19} />}
                                    </button>

                                </div>

                                {errors.password && (
                                    <small id="password-error" className="register-error">
                                        {errors.password}
                                    </small>
                                )}

                            </div>

                            {/* CONFIRM PASSWORD */}
                            <div className="register-field">

                                <label htmlFor="confirm-password">
                                    Confirm password
                                </label>

                                <div className="password-wrapper">

                                    <input
                                        id="confirm-password"
                                        type={showConfirmPassword ? 'text' : 'password'}
                                        placeholder="Confirm your password"
                                        value={confirmPassword}
                                        onChange={(e) => {
                                            setConfirmPassword(e.target.value);
                                            setErrors(prev => ({
                                                ...prev,
                                                confirmPassword: '',
                                                form: ''
                                            }));
                                        }}
                                        autoComplete="new-password"
                                        aria-invalid={!!errors.confirmPassword}
                                        aria-describedby="confirm-password-error"
                                    />

                                    <button
                                        type="button"
                                        className="toggle-password"
                                        onClick={() =>
                                            setShowConfirmPassword(!showConfirmPassword)
                                        }
                                        aria-label={
                                            showConfirmPassword
                                                ? 'Hide confirm password'
                                                : 'Show confirm password'
                                        }
                                    >
                                        {showConfirmPassword
                                            ? <EyeOff size={19} />
                                            : <Eye size={19} />}
                                    </button>

                                </div>

                                {errors.confirmPassword && (
                                    <small id="confirm-password-error" className="register-error">
                                        {errors.confirmPassword}
                                    </small>
                                )}

                            </div>

                            {/* BACKEND / NETWORK ERROR */}
                            {errors.form && (
                                <small className="register-error form-error" role="alert">
                                    {errors.form}
                                </small>
                            )}

                            {/* REGISTER BUTTON */}
                            <button
                                type="submit"
                                className="register-button"
                                disabled={loading}
                            >
                                {loading ? 'Creating account...' : 'Register now'}
                            </button>

                        </form>

                        {/* GOOGLE DIVIDER */}
                        <div className="register-divider">
                            <span>or continue with</span>
                        </div>

                        {/* GOOGLE BUTTON */}
                        <button type="button" className="google-register-btn">
                            <img
                                src="https://www.gstatic.com/firebasejs/ui/2.0.0/images/auth/google.svg"
                                alt="Google"
                            />
                            Continue with Google
                        </button>

                        {/* LOGIN LINK */}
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
