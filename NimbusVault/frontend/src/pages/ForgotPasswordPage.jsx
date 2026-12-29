
import { useState } from 'react';
import { Link } from 'react-router-dom';
import './ForgotPasswordPage.css';

function ForgotPasswordPage() {

    const [email, setEmail] = useState('');
    const [error, setError] = useState('');
    const [message, setMessage] = useState('');
    const [isLoading, setIsLoading] = useState(false);

    const handleSubmit = async (e) => {
        e.preventDefault();

        setError('');
        setMessage('');

        const trimmedEmail = email.trim();

        if (!trimmedEmail) {
            setError('Please enter your email address.');
            return;
        }

        const emailRegex = /^[^\s@]+@[^\s@]+\.[^\s@]+$/;

        if (!emailRegex.test(trimmedEmail)) {
            setError('Please enter a valid email address.');
            return;
        }

        try {
            setIsLoading(true);

            const response = await fetch(
                `${(import.meta.env.VITE_API_BASE_URL || 'http://localhost:8080/api/v1')}/auth/forgot-password/check-email`,
                {
                    method: 'POST',
                    headers: {
                        'Content-Type': 'application/json'
                    },
                    body: JSON.stringify({
                        email: trimmedEmail
                    })
                }
            );

            const responseText = await response.text();

            let data;

            try {
                data = JSON.parse(responseText);
            } catch {
                data = responseText;
            }

            if (!response.ok) {
                const errorMessage =
                    typeof data === 'string'
                        ? data
                        : data?.message || 'Unable to send reset link.';

                setError(errorMessage);
                return;
            }

            setEmail(trimmedEmail);

            setMessage(
                typeof data === 'string'
                    ? data
                    : data?.message || 'Password reset link sent successfully. Please check your email.'
            );

        } catch (err) {
            setError(
                'Unable to connect to the server. Please try again.'
            );
        } finally {
            setIsLoading(false);
        }
    };

    return (
        <div className="forgot-password-container">

            <div className="forgot-password-card">

                <h1>Forgot Password?</h1>

                <p>
                    Enter your registered email address.
                    We will send you a password reset link.
                </p>

                <form onSubmit={handleSubmit}>

                    <div className="form-group">

                        <label htmlFor="email">
                            Email Address
                        </label>

                        <input
                            type="email"
                            id="email"
                            placeholder="Enter your registered email"
                            value={email}
                            onChange={(e) => {
                                setEmail(e.target.value);
                                setError('');
                                setMessage('');
                            }}
                            disabled={isLoading}
                        />

                    </div>

                    {error && (
                        <div className="error-message">
                            {error}
                        </div>
                    )}

                    {message && (
                        <div className="success-message">
                            {message}
                        </div>
                    )}

                    <button
                        type="submit"
                        disabled={isLoading}
                    >
                        {isLoading
                            ? 'Sending...'
                            : 'Send Reset Link'}
                    </button>

                </form>

                <div className="back-to-login">
                    <Link to="/login">
                        Back to Login
                    </Link>
                </div>

            </div>

        </div>
    );
}

export default ForgotPasswordPage;
