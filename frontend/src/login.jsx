
import React, { useState } from "react";
import {
    ShieldCheck,
    Bot,
    Ticket,
    Lock,
    Mail,
    User,
    Eye,
    EyeOff,
    Moon,
    Sun,
    ArrowRight,
    LoaderCircle
} from "lucide-react";

import "./Login.css";

function Login({
    mode,
    setMode,
    form,
    setForm,
    auth,
    busy,
    error,
    setError
}) {
    const [showPassword, setShowPassword] = useState(false);
    const [darkMode, setDarkMode] = useState(false);

    const isRegister = mode === "register";

    let strength = 0;

    if (form.password.length >= 8) strength++;
    if (/[A-Z]/.test(form.password)) strength++;
    if (/[0-9]/.test(form.password)) strength++;
    if (/[^a-zA-Z0-9]/.test(form.password)) strength++;

    const strengthLabels = [
        "Weak",
        "Weak",
        "Fair",
        "Good",
        "Strong"
    ];

    const changeMode = (newMode) => {
        setMode(newMode);
        setError("");
        setShowPassword(false);

        setForm({
            name: "",
            email: form.email,
            password: ""
        });
    };

    return (
        <div className={`login-page ${darkMode ? "login-dark" : ""}`}>

            <div className="login-intro">

                <div className="login-brand">
                    <div className="login-logo">
                        <ShieldCheck size={30} />
                    </div>
                    <span>ResolveIT</span>
                </div>

                <div className="login-intro-content">

                    <span className="login-tag">
                        AI-POWERED IT HELPDESK
                    </span>

                    <h1>
                        IT support.
                        <br />
                        <span>Made smarter.</span>
                    </h1>

                    <p>
                        Manage incidents, resolve technical issues
                        and get intelligent assistance in one
                        secure workspace.
                    </p>

                    <div className="login-features">

                        <div className="login-feature">
                            <div className="feature-icon">
                                <Bot size={24} />
                            </div>
                            <div>
                                <h3>AI-powered assistance</h3>
                                <p>
                                    Instant IT solutions with Google Gemini.
                                </p>
                            </div>
                        </div>

                        <div className="login-feature">
                            <div className="feature-icon">
                                <Ticket size={24} />
                            </div>
                            <div>
                                <h3>Incident management</h3>
                                <p>
                                    Create, track and resolve support tickets.
                                </p>
                            </div>
                        </div>

                        <div className="login-feature">
                            <div className="feature-icon">
                                <ShieldCheck size={24} />
                            </div>
                            <div>
                                <h3>Secure workspace</h3>
                                <p>
                                    Role-based access for your IT team.
                                </p>
                            </div>
                        </div>

                    </div>

                </div>

                <div className="login-intro-footer">
                    <span className="login-status-dot"></span>
                    Intelligent IT Service Management
                </div>

                <div className="login-circle circle-one"></div>
                <div className="login-circle circle-two"></div>

            </div>

            <div className="login-right">

                <button
                    type="button"
                    className="login-theme-button"
                    onClick={() => setDarkMode(!darkMode)}
                    aria-label="Switch color theme"
                >
                    {darkMode ? <Sun size={18} /> : <Moon size={18} />}
                    {darkMode ? "Light mode" : "Dark mode"}
                </button>

                <div className="login-form-container">

                    <div className="login-heading">
                        <div className="login-mobile-logo">
                            <ShieldCheck size={28} />
                        </div>

                        <h2>
                            {isRegister
                                ? "Create your account"
                                : "Welcome back"}
                        </h2>

                        <p>
                            {isRegister
                                ? "Get started with ResolveIT today."
                                : "Sign in to your ResolveIT workspace."}
                        </p>
                    </div>

                    <div className="login-tabs">

                        <button
                            type="button"
                            disabled={busy}
                            className={!isRegister ? "selected" : ""}
                            onClick={() => changeMode("login")}
                        >
                            Sign in
                        </button>

                        <button
                            type="button"
                            disabled={busy}
                            className={isRegister ? "selected" : ""}
                            onClick={() => changeMode("register")}
                        >
                            Create account
                        </button>

                    </div>

                    {error && (
                        <div className="login-error" role="alert">
                            {error}
                        </div>
                    )}

                    <form onSubmit={auth} className="login-form">

                        {isRegister && (
                            <div className="login-field">

                                <label htmlFor="login-name">
                                    Full name
                                </label>

                                <div className="login-input-box">
                                    <User size={18} />

                                    <input
                                        id="login-name"
                                        type="text"
                                        required
                                        autoComplete="name"
                                        placeholder="Enter your full name"
                                        value={form.name}
                                        onChange={e =>
                                            setForm({
                                                ...form,
                                                name: e.target.value
                                            })
                                        }
                                    />
                                </div>

                            </div>
                        )}

                        <div className="login-field">

                            <label htmlFor="login-email">
                                Email address
                            </label>

                            <div className="login-input-box">
                                <Mail size={18} />

                                <input
                                    id="login-email"
                                    type="email"
                                    required
                                    autoComplete="email"
                                    placeholder="you@company.com"
                                    value={form.email}
                                    onChange={e =>
                                        setForm({
                                            ...form,
                                            email: e.target.value
                                        })
                                    }
                                />
                            </div>

                        </div>

                        <div className="login-field">

                            <label htmlFor="login-password">
                                Password
                            </label>

                            <div className="login-input-box">
                                <Lock size={18} />

                                <input
                                    id="login-password"
                                    type={showPassword ? "text" : "password"}
                                    required
                                    minLength={isRegister ? 8 : undefined}
                                    maxLength={72}
                                    autoComplete={
                                        isRegister
                                            ? "new-password"
                                            : "current-password"
                                    }
                                    placeholder="Enter your password"
                                    value={form.password}
                                    onChange={e =>
                                        setForm({
                                            ...form,
                                            password: e.target.value
                                        })
                                    }
                                />

                                <button
                                    type="button"
                                    className="login-password-toggle"
                                    onClick={() =>
                                        setShowPassword(!showPassword)
                                    }
                                    aria-label={
                                        showPassword
                                            ? "Hide password"
                                            : "Show password"
                                    }
                                >
                                    {showPassword
                                        ? <EyeOff size={18} />
                                        : <Eye size={18} />}
                                </button>

                            </div>

                            {isRegister && form.password && (
                                <div className="password-strength">

                                    <div className="strength-bars">
                                        {[1, 2, 3, 4].map(number => (
                                            <span
                                                key={number}
                                                className={
                                                    number <= Math.max(1, strength)
                                                        ? `strength-${strength}`
                                                        : ""
                                                }
                                            />
                                        ))}
                                    </div>

                                    <small>
                                        Password strength:{" "}
                                        {strengthLabels[strength]}
                                    </small>

                                    <small>
                                        Use at least 8 characters.
                                    </small>

                                </div>
                            )}

                        </div>

                        <button
                            type="submit"
                            className="login-submit"
                            disabled={busy}
                        >
                            {busy ? (
                                <>
                                    <LoaderCircle
                                        size={19}
                                        className="login-spinner"
                                    />
                                    Please wait...
                                </>
                            ) : (
                                <>
                                    {isRegister
                                        ? "Create account"
                                        : "Sign in"}

                                    <ArrowRight size={19} />
                                </>
                            )}
                        </button>

                    </form>

                    <div className="login-switch">

                        {isRegister
                            ? "Already have an account?"
                            : "New to ResolveIT?"}

                        <button
                            type="button"
                            disabled={busy}
                            onClick={() =>
                                changeMode(
                                    isRegister ? "login" : "register"
                                )
                            }
                        >
                            {isRegister ? "Sign in" : "Create account"}
                        </button>

                    </div>

                    <div className="login-secure">
                        <ShieldCheck size={16} />
                        Secure, role-based authentication
                    </div>

                </div>

                <footer className="login-footer">
                    © {new Date().getFullYear()} ResolveIT.
                    IT Service Management.
                </footer>

            </div>

        </div>
    );
}

export default Login;