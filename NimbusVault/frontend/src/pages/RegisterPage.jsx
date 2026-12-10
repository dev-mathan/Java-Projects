
import { Link } from 'react-router-dom';

function RegisterPage() {
    return (
        <main className="register-page">

            <div className="register-card">

                {/* Left promotional section */}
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
                    <h2>Your Files. Securely Stored.Always Accessible.</h2>

    <p>
        Store, manage, and share your files effortlessly
        with NimbusVault. Access your important documents
        anytime, anywhere, with secure cloud storage.
    </p>
</div>

                </section>

                {/* Right registration section */}
                <section className="register-right">

                    <div className="register-form-container">

                        <h2>Register</h2>

                        <p className="register-subtitle">
                            Explore NimbusVault and manage your files securely.
                        </p>

                        <form className="register-form">

                            <div className="register-field">
                                <label>Username</label>
                                <input
                                    type="text"
                                    placeholder="Enter your username"
                                />
                            </div>

                            <div className="register-field">
                                <label>Email</label>
                                <input
                                    type="email"
                                    placeholder="Enter your email"
                                />
                            </div>

                            <div className="register-field">
                                <label>Password</label>
                                <input
                                    type="password"
                                    placeholder="Enter your password"
                                />
                            </div>

                            <div className="register-field">
                                <label>Confirm password</label>
                                <input
                                    type="password"
                                    placeholder="Confirm your password"
                                />
                            </div>

                            <button type="button" className="register-button">
                                Register now
                            </button>
                            </form>

                            <div className="register-divider">
                                   <span>or continue with</span>
                            </div>

                            <button type="button" className="google-register-btn">
               <img src="https://www.gstatic.com/firebasejs/ui/2.0.0/images/auth/google.svg"alt="Google"/>
                        Continue with Google
                            </button>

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
