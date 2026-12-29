
import { useEffect, useState } from 'react';
import { Link, useSearchParams, useNavigate } from 'react-router-dom';
import './ResetPasswordPage.css';

const API_URL = `${(import.meta.env.VITE_API_BASE_URL || 'http://localhost:8080/api/v1')}/auth`;

function ResetPasswordPage() {
    const [searchParams] = useSearchParams();
    const navigate = useNavigate();
    const token = searchParams.get('token');

    const [email, setEmail] = useState('');
    const [otp, setOtp] = useState('');
    const [newPassword, setNewPassword] = useState('');
    const [confirmPassword, setConfirmPassword] = useState('');

    const [showNewPassword, setShowNewPassword] = useState(false);
    const [showConfirmPassword, setShowConfirmPassword] = useState(false);

    const [step, setStep] = useState('loading');
    const [message, setMessage] = useState('');
    const [error, setError] = useState('');
    const [isLoading, setIsLoading] = useState(false);

    // Read API response.
    const readResponse = async (response) => {
        const text = await response.text();

        try {
            return JSON.parse(text);
        } catch {
            return text;
        }
    };

    // Extract message from API response.
    const getMessage = (data, fallback) => {
        return typeof data === 'string'
            ? data
            : data?.message || fallback;
    };

    // STEP 1: Verify password reset link.
    useEffect(() => {
        const verifyLink = async () => {
            if (!token) {
                setError('Password reset token is missing.');
                setStep('invalid');
                return;
            }

            try {
                const response = await fetch(
                    `${API_URL}/verify-password-reset-link?token=${encodeURIComponent(token)}`
                );

                const data = await readResponse(response);

                if (!response.ok) {
                    setError(
                        getMessage(data, 'Invalid or expired reset link.')
                    );
                    setStep('invalid');
                    return;
                }

                setMessage(
                    getMessage(data, 'Email reset link verified successfully.')
                );

                setStep('email');

            } catch {
                setError('Unable to connect to the server.');
                setStep('invalid');
            }
        };

        verifyLink();
    }, [token]);

    // STEP 2: Send OTP.
    const handleSendOtp = async (e) => {
        e.preventDefault();

        setError('');
        setMessage('');

        if (!email.trim()) {
            setError('Please enter your registered email.');
            return;
        }

        try {
            setIsLoading(true);

            const response = await fetch(
                `${API_URL}/forgot-password/send-otp`,
                {
                    method: 'POST',
                    headers: {
                        'Content-Type': 'application/json'
                    },
                    body: JSON.stringify({
                        email: email.trim()
                    })
                }
            );

            const data = await readResponse(response);

            if (!response.ok) {
                setError(
                    getMessage(data, 'Unable to send OTP.')
                );
                return;
            }

            setMessage(
                getMessage(data, 'OTP sent successfully. Check your email.')
            );

            setStep('otp');

        } catch {
            setError('Unable to connect to the server.');
        } finally {
            setIsLoading(false);
        }
    };

    // STEP 3: Verify OTP.
    const handleVerifyOtp = async (e) => {
        e.preventDefault();

        setError('');
        setMessage('');

        if (!/^\d{6}$/.test(otp)) {
            setError('OTP must contain exactly 6 digits.');
            return;
        }

        try {
            setIsLoading(true);

            const response = await fetch(
                `${API_URL}/forgot-password/verify-otp`,
                {
                    method: 'POST',
                    headers: {
                        'Content-Type': 'application/json'
                    },
                    body: JSON.stringify({
                        email: email.trim(),
                        otp: otp
                    })
                }
            );

            const data = await readResponse(response);

            if (!response.ok) {
                setError(
                    getMessage(data, 'Invalid or expired OTP.')
                );
                return;
            }

            setMessage(
                getMessage(data, 'OTP verified successfully.')
            );

            setStep('password');

        } catch {
            setError('Unable to connect to the server.');
        } finally {
            setIsLoading(false);
        }
    };

    // STEP 4: Resend OTP.
    const handleResendOtp = async () => {
        setError('');
        setMessage('');

        try {
            setIsLoading(true);

            const response = await fetch(
                `${API_URL}/forgot-password/resend-otp`,
                {
                    method: 'POST',
                    headers: {
                        'Content-Type': 'application/json'
                    },
                    body: JSON.stringify({
                        email: email.trim()
                    })
                }
            );

            const data = await readResponse(response);

            if (!response.ok) {
                setError(
                    getMessage(data, 'Unable to resend OTP.')
                );
                return;
            }

            setMessage(
                getMessage(data, 'A new OTP has been sent to your email.')
            );

            setOtp('');

        } catch {
            setError('Unable to connect to the server.');
        } finally {
            setIsLoading(false);
        }
    };

    // STEP 5: Reset password.
    const handleResetPassword = async (e) => {
        e.preventDefault();

        setError('');
        setMessage('');

        if (newPassword.length < 8) {
            setError('Password must contain at least 8 characters.');
            return;
        }

        if (newPassword !== confirmPassword) {
            setError('Passwords do not match.');
            return;
        }

        try {
            setIsLoading(true);

            const response = await fetch(
                `${API_URL}/reset-password`,
                {
                    method: 'POST',
                    headers: {
                        'Content-Type': 'application/json'
                    },
                    body: JSON.stringify({
                        email: email.trim(),
                        newPassword,
                        confirmPassword
                    })
                }
            );

            const data = await readResponse(response);

            if (!response.ok) {
                setError(
                    getMessage(data, 'Unable to reset password.')
                );
                return;
            }

            setMessage(
                getMessage(data, 'Password reset successfully.')
            );

            setStep('success');

        } catch {
            setError('Unable to connect to the server.');
        } finally {
            setIsLoading(false);
        }
    };

    return (
        <div className="reset-password-container">

            <div className="reset-password-card">

                <h1>Reset Password</h1>

                <p className="reset-description">
                    Complete the steps below to reset your NimbusVault password.
                </p>

                {/* Loading */}
                {step === 'loading' && (
                    <p>Verifying your password reset link...</p>
                )}

                {/* Error messages for normal steps only */}
                {error && step !== 'invalid' && (
                    <div className="reset-error">
                        {error}
                    </div>
                )}

                {/* Success messages for normal steps */}
                {message && step !== 'invalid' && step !== 'success' && (
                    <div className="reset-success">
                        {message}
                    </div>
                )}

                {/* STEP 1: EMAIL */}
                {step === 'email' && (
                    <form onSubmit={handleSendOtp}>

                        <label>Email Address</label>

                        <input
                            type="email"
                            placeholder="Enter your registered email"
                            value={email}
                            onChange={(e) => setEmail(e.target.value)}
                            required
                            disabled={isLoading}
                        />

                        <button type="submit" disabled={isLoading}>
                            {isLoading ? 'Sending...' : 'Send OTP'}
                        </button>

                    </form>
                )}

                {/* STEP 2: OTP */}
                {step === 'otp' && (
                    <form onSubmit={handleVerifyOtp}>

                        <label>Enter 6-Digit OTP</label>

                        <input
                            type="text"
                            inputMode="numeric"
                            maxLength="6"
                            placeholder="Enter OTP"
                            value={otp}
                            onChange={(e) =>
                                setOtp(
                                    e.target.value.replace(/\D/g, '').slice(0, 6)
                                )
                            }
                            required
                            disabled={isLoading}
                        />

                        <button type="submit" disabled={isLoading}>
                            {isLoading ? 'Verifying...' : 'Verify OTP'}
                        </button>

                        <button
                            type="button"
                            className="resend-button"
                            onClick={handleResendOtp}
                            disabled={isLoading}
                        >
                            {isLoading ? 'Please wait...' : 'Resend OTP'}
                        </button>

                    </form>
                )}

              
{/* STEP 3: NEW PASSWORD */}
{step === 'password' && (
    <form onSubmit={handleResetPassword}>

        {/* New Password */}
        <label>New Password</label>

        <div className="password-input-wrapper">

            <input
                type={showNewPassword ? 'text' : 'password'}
                placeholder="Enter new password"
                value={newPassword}
                onChange={(e) => setNewPassword(e.target.value)}
                required
                disabled={isLoading}
            />

            <button
                type="button"
                className="password-toggle"
                onClick={() => setShowNewPassword(!showNewPassword)}
                aria-label={showNewPassword ? 'Hide password' : 'Show password'}
                disabled={isLoading}
            >
                {showNewPassword ? (
                    /* Eye Off Icon */
                    <svg viewBox="0 0 24 24" aria-hidden="true">
                        <path d="M3 3L21 21" />
                        <path d="M10.58 10.58a2 2 0 002.83 2.83" />
                        <path d="M9.88 5.09A10.97 10.97 0 0112 4.5c5.5 0 9.5 7.5 9.5 7.5a15.8 15.8 0 01-3.08 3.8" />
                        <path d="M6.61 6.61C4.1 8.15 2.5 12 2.5 12s4 7.5 9.5 7.5c1.4 0 2.67-.4 3.8-1.05" />
                    </svg>
                ) : (
                    /* Eye Icon */
                    <svg viewBox="0 0 24 24" aria-hidden="true">
                        <path d="M2.5 12s3.5-7.5 9.5-7.5 9.5 7.5 9.5 7.5-3.5 7.5-9.5 7.5S2.5 12 2.5 12Z" />
                        <circle cx="12" cy="12" r="3" />
                    </svg>
                )}
            </button>

        </div>

        {/* Confirm Password */}
        <label>Confirm New Password</label>

        <div className="password-input-wrapper">

            <input
                type={showConfirmPassword ? 'text' : 'password'}
                placeholder="Confirm new password"
                value={confirmPassword}
                onChange={(e) => setConfirmPassword(e.target.value)}
                required
                disabled={isLoading}
            />

            <button
                type="button"
                className="password-toggle"
                onClick={() => setShowConfirmPassword(!showConfirmPassword)}
                aria-label={
                    showConfirmPassword ? 'Hide password' : 'Show password'
                }
                disabled={isLoading}
            >
                {showConfirmPassword ? (
                    /* Eye Off Icon */
                    <svg viewBox="0 0 24 24" aria-hidden="true">
                        <path d="M3 3L21 21" />
                        <path d="M10.58 10.58a2 2 0 002.83 2.83" />
                        <path d="M9.88 5.09A10.97 10.97 0 0112 4.5c5.5 0 9.5 7.5 9.5 7.5a15.8 15.8 0 01-3.08 3.8" />
                        <path d="M6.61 6.61C4.1 8.15 2.5 12 2.5 12s4 7.5 9.5 7.5c1.4 0 2.67-.4 3.8-1.05" />
                    </svg>
                ) : (
                    /* Eye Icon */
                    <svg viewBox="0 0 24 24" aria-hidden="true">
                        <path d="M2.5 12s3.5-7.5 9.5-7.5 9.5 7.5 9.5 7.5-3.5 7.5-9.5 7.5S2.5 12 2.5 12Z" />
                        <circle cx="12" cy="12" r="3" />
                    </svg>
                )}
            </button>

        </div>

        <button type="submit" disabled={isLoading}>
            {isLoading ? 'Resetting...' : 'Reset Password'}
        </button>

    </form>
)}

{/* INVALID LINK */}
{step === 'invalid' && (
    <div className="reset-invalid">

        <div className="reset-error">
            {error || 'Your reset link is invalid or expired.'}
        </div>

        <Link
            to="/forgot-password"
            className="reset-action-link"
        >
            Request a New Reset Link
        </Link>

    </div>
)}


                {/* SUCCESS */}
                {step === 'success' && (
                    <div className="reset-complete">

                        <h2>Password Changed Successfully!</h2>

                        <p>
                            You can now log in using your new password.
                        </p>

                        <button
                            type="button"
                            onClick={() => navigate('/login')}
                        >
                            Go to Login
                        </button>

                    </div>
                )}

                {/* Back to Login */}
                {step !== 'success' && (
                    <div className="reset-back-link">
                        <Link to="/login">
                            Back to Login
                        </Link>
                    </div>
                )}

            </div>

        </div>
    );
}

export default ResetPasswordPage;
