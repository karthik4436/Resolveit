
import React, { useEffect, useMemo, useState, useRef } from "react";
import Login from "./login";
import {
    Activity,
    Bot, Moon, Sun, ArrowRight,
    AlertCircle,
    CheckCircle2,
    Clock3,
    Plus,
    LogOut,
    Search,
    Ticket as TicketIcon,
    Trash2,
    RefreshCw,
    ShieldCheck
} from "lucide-react";

import ReactMarkdown from "react-markdown";
import remarkGfm from "remark-gfm";
import api, { setToken } from "./api";
import "./ai-assistant.css";
import "./Dashboard.css";

const empty = {
    title: "",
    description: "",
    priority: "MEDIUM",
    category: "OTHER"
};

function App() {

    const [page, setPage] = useState("Overview");
    const [dark, setDark] = useState(false);
    const [user, setUser] = useState(null);
    const [mode, setMode] = useState("login");

    const [form, setForm] = useState({
        name: "",
        email: "",
        password: ""
    });

    const [tickets, setTickets] = useState([]);
    const [people, setPeople] = useState([]);
    const [draft, setDraft] = useState(empty);
    const [editing, setEditing] = useState(null);
    const [showForm, setShowForm] = useState(false);

    const [query, setQuery] = useState("");
    const [filter, setFilter] = useState("ALL");
    const [error, setError] = useState("");
    const [busy, setBusy] = useState(false);

    const [question, setQuestion] = useState("");
    const [answer, setAnswer] = useState("");
    const [aiBusy, setAiBusy] = useState(false);
    const [copyStatus, setCopyStatus] = useState("");

    const aiSession = useRef(0);

    // Load incidents based on user role
    const load = async () => {
        try {
            let url = "/tickets";

            if (user.role === "ADMIN") {
                url = "/admin/tickets";
            } else if (user.role === "TECHNICIAN") {
                url = "/technician/tickets";
            }

            const response = await api.get(url);
            setTickets(response.data);

            if (user.role === "ADMIN") {
                const result = await api.get("/admin/users");
                setPeople(result.data);
            }

        } catch (e) {
            if (e.response?.status === 401) return;

            setError(
                e.response?.data?.message ||
                "Could not load tickets."
            );
        }
    };

    useEffect(() => {
        if (user) {
            load();
        }
    }, [user]);

    // Logout
    const logout = (message = "") => {
        aiSession.current++;
        setPage("Overview");
        setFilter("ALL");
        setQuery("");

        setToken(null);
        setUser(null);
        setTickets([]);
        setPeople([]);
        setQuestion("");
        setAnswer("");
        setAiBusy(false);
        setCopyStatus("");
        setShowForm(false);
        setEditing(null);
        setDraft(empty);
        setForm({ name: "", email: "", password: "" });
        setError(typeof message === "string" ? message : "");
    };

    useEffect(() => {
        const handleExpiry = () => {
            logout("Your session has expired. Please sign in again.");
        };

        window.addEventListener("auth-expired", handleExpiry);

        return () => {
            window.removeEventListener("auth-expired", handleExpiry);
        };
    }, []);

    // Login and registration
    const auth = async (e) => {
        e.preventDefault();
        setBusy(true);
        setError("");

        try {
            let payload = form;

            if (mode === "login") {
                payload = {
                    email: form.email,
                    password: form.password
                };
            }

            const response = await api.post(
                "/auth/" + mode,
                payload
            );

            const { token, ...profile } = response.data;

            setToken(token);
            setUser(profile);
            setForm({ name: "", email: "", password: "" });

        } catch (e) {
            setError(
                e.response?.data?.message ||
                "Authentication failed."
            );
        } finally {
            setBusy(false);
        }
    };

    // Gemini AI assistant
    const askAI = async (e) => {
        e.preventDefault();

        if (!question.trim() || aiBusy) return;

        const session = aiSession.current;

        setAiBusy(true);
        setAnswer("");
        setCopyStatus("");

        try {
            const response = await api.post("/knowledge", {
                question: question.trim()
            });

            if (session === aiSession.current) {
                setAnswer(
                    response.data.answer || "No response received."
                );
            }

        } catch (e) {
            if (session === aiSession.current) {
                setAnswer("Unable to contact the AI assistant.");
            }
        } finally {
            if (session === aiSession.current) {
                setAiBusy(false);
            }
        }
    };

    const clearAI = () => {
        setQuestion("");
        setAnswer("");
        setCopyStatus("");
    };

    const copyAnswer = async () => {
        try {
            await navigator.clipboard.writeText(answer);
            setCopyStatus("Copied successfully");
        } catch (e) {
            setCopyStatus("Unable to copy response");
        }
    };

    const raiseIncident = () => {
        setEditing(null);

        setDraft({
            ...empty,
            title: question.trim().slice(0, 180),
            description: question.trim()
        });

        setShowForm(true);
    };

    // Create or update incident
    const save = async (e) => {
        e.preventDefault();
        setError("");

        try {
            if (editing) {
                const ticket = tickets.find(t => t.id === editing);

                await api.put("/tickets/" + editing, {
                    ...draft,
                    status: ticket?.status
                });
            } else {
                await api.post("/tickets", draft);
            }

            setShowForm(false);
            setEditing(null);
            setDraft(empty);

            await load();

        } catch (e) {
            setError(
                e.response?.data?.message ||
                "Unable to save incident."
            );
        }
    };

    const newIncident = () => {
        setEditing(null);
        setDraft(empty);
        setShowForm(true);
    };

    const edit = (ticket) => {
        setEditing(ticket.id);

        setDraft({
            title: ticket.title,
            description: ticket.description,
            priority: ticket.priority,
            category: ticket.category
        });

        setShowForm(true);
    };

    const updateStatus = async (ticket, newStatus) => {
        try {
            if (user.role !== "USER") {
                await api.put(
                    "/" + user.role.toLowerCase() +
                    "/tickets/" + ticket.id + "/status",
                    { status: newStatus }
                );
            } else {
                await api.put("/tickets/" + ticket.id, {
                    title: ticket.title,
                    description: ticket.description,
                    priority: ticket.priority,
                    category: ticket.category,
                    status: newStatus
                });
            }

            await load();

        } catch (e) {
            setError("Unable to update status.");
        }
    };

    const remove = async (id) => {
        if (!window.confirm("Delete this incident?")) return;

        try {
            await api.delete("/tickets/" + id);
            await load();
        } catch (e) {
            setError("Unable to delete incident.");
        }
    };

    // Administrator operations
    const makeTechnician = async (id) => {
        try {
            await api.put("/admin/technicians/" + id);
            await load();
        } catch (e) {
            setError("Technician promotion failed.");
        }
    };

    const assignTechnician = async (ticketId, technicianId) => {
        try {
            await api.put(
                "/admin/tickets/" + ticketId +
                "/assign/" + technicianId
            );

            await load();

        } catch (e) {
            setError("Technician assignment failed.");
        }
    };

    const getStatuses = (ticket) => {
        const statuses = [ticket.status];

        if (user.role === "USER") {
            if (ticket.status === "RESOLVED") {
                statuses.push("CLOSED");
            }

            return statuses;
        }

        if (ticket.status === "OPEN") {
            statuses.push("ESCALATED");
        } else if (ticket.status === "ASSIGNED") {
            statuses.push("IN_PROGRESS", "ESCALATED");
        } else if (ticket.status === "IN_PROGRESS") {
            statuses.push("RESOLVED", "ESCALATED");
        } else if (
            ticket.status === "RESOLVED" &&
            user.role === "ADMIN"
        ) {
            statuses.push("CLOSED");
        }

        return statuses;
    };

    // Search and filter incidents
    const filtered = useMemo(() => {
        return tickets.filter(ticket => {
            const matchesStatus =
                filter === "ALL" || ticket.status === filter ||
                (filter === "DONE" && ["RESOLVED", "CLOSED"].includes(ticket.status));

            const text =
                `${ticket.title} ${ticket.description} ${ticket.category}`;

            const matchesSearch = text.toLowerCase()
                .includes(query.toLowerCase());

            return matchesStatus && matchesSearch;
        });
    }, [tickets, filter, query]);

    const counts = {
        total: tickets.length,

        open: tickets.filter(
            t => t.status === "OPEN"
        ).length,

        progress: tickets.filter(
            t => t.status === "IN_PROGRESS"
        ).length,

        resolved: tickets.filter(
            t => t.status === "RESOLVED" ||
                 t.status === "CLOSED"
        ).length
    };

    // Login and registration page
    if (!user) {
    return (
            <Login
                mode={mode}
                setMode={setMode}
                form={form}
                setForm={setForm}
                auth={auth}
                busy={busy}
                error={error}
                setError={setError}
            />
        );
    }

    const openIncidents = (status = "ALL") => {
        setFilter(status);
        setQuery("");
        setPage("My incidents");
    };

    // Main dashboard
    return (
        <div className={"app dashboard" + (dark ? " dashboard-dark" : "")}>

            <aside className="sidebar">

                <div className="brand">
                    <span className="brand-mark small">
                        <ShieldCheck />
                    </span>

                    <b>ResolveIT</b>
                </div>

                <div className="side-label">
                    WORKSPACE
                </div>

                <nav className="dashboard-nav" aria-label="Workspace">
                    {[
                        ["Overview", Activity],
                        ["My incidents", TicketIcon],
                        ["AI Assistant", Bot],
                        ...(user.role === "ADMIN" ? [["Technicians", ShieldCheck]] : [])
                    ].map(([name, Icon]) => (
                        <button key={name} type="button"
                            className={"nav" + (page === name ? " active" : "")}
                            aria-current={page === name ? "page" : undefined}
                            onClick={() => name === "My incidents" ? openIncidents() : setPage(name)}>
                            <Icon size={18} /> {name}
                        </button>
                    ))}
                </nav>

                <div className="side-bottom">

                    <div className="avatar">
                        {user.name?.[0]?.toUpperCase()}
                    </div>

                    <div className="user-meta">
                        <b>{user.name}</b>
                        <span>{user.email}</span>
                    </div>

                    <button
                        className="icon-btn"
                        title="Sign out"
                        onClick={() => logout()}
                    >
                        <LogOut size={17} />
                    </button>

                </div>

            </aside>

            <main className="main">

                <header className="topbar">

                    <div>
                        <span className="eyebrow">
                            WORKSPACE / {page.toUpperCase()}
                        </span>

                        <h2>
                            {page}
                        </h2>
                    </div>

                    <div className="top-actions">
                        <button className="secondary" type="button" aria-label="Toggle dark mode" onClick={() => setDark(!dark)}>
                            {dark ? <Sun size={18} /> : <Moon size={18} />}
                        </button>

                        <span className="user-pill">
                            <span className="online" />
                            {user.name}
                        </span>

                        <button
                            className="primary"
                            onClick={newIncident}
                        >
                            <Plus size={17} />
                            New incident
                        </button>

                    </div>

                </header>

                <section className="content">

                    {error && (
                        <div className="alert">
                            {error}

                            <button onClick={() => setError("")}>
                                Dismiss
                            </button>
                        </div>
                    )}

                    {page === "Overview" && <>
                    <div className="welcome dashboard-banner">

                        <div>
                            <h1>
                                Good to see you,{" "}
                                {user.name?.split(" ")[0]}.
                            </h1>

                            <p className="muted">
                                Manage your support requests and get technical help.
                            </p>
                        </div>

                        <button
                            className="secondary"
                            onClick={load}
                        >
                            <RefreshCw size={15} />
                            Refresh
                        </button>

                    </div>

                    <div className="stats">

                        <Stat
                            icon={<TicketIcon />}
                            label="Total incidents"
                            value={counts.total}
                            tone="blue"
                            onClick={() => openIncidents("ALL")}
                        />

                        <Stat
                            icon={<AlertCircle />}
                            label="Open"
                            value={counts.open}
                            tone="orange"
                            onClick={() => openIncidents("OPEN")}
                        />

                        <Stat
                            icon={<Clock3 />}
                            label="In progress"
                            value={counts.progress}
                            tone="purple"
                            onClick={() => openIncidents("IN_PROGRESS")}
                        />

                        <Stat
                            icon={<CheckCircle2 />}
                            label="Resolved"
                            value={counts.resolved}
                            tone="green"
                            onClick={() => openIncidents("DONE")}
                        />

                    </div>

                    <div className="dashboard-quick">
                        <button onClick={newIncident}><Plus /> <span><b>Report an issue</b><small>Create a support ticket</small></span><ArrowRight /></button>
                        <button onClick={() => setPage("AI Assistant")}><Bot /> <span><b>Ask AI Assistant</b><small>Get help from Gemini</small></span><ArrowRight /></button>
                    </div>
                    <section className="panel dashboard-recent">
                        <div className="panel-head"><h3>Recent incidents</h3><button className="secondary" onClick={() => openIncidents()}>View all</button></div>
                        {tickets.length === 0 && <p className="dashboard-no-tickets">No incidents yet.</p>}
                        {[...tickets].sort((a,b) => new Date(b.createdAt) - new Date(a.createdAt)).slice(0,5).map(ticket => (
                            <button className="recent-row" key={ticket.id} onClick={() => { openIncidents(); setQuery(ticket.title); }}>
                                <TicketIcon size={18}/><span>{ticket.title}</span><Status value={ticket.status}/>
                            </button>
                        ))}
                    </section>
                    </>}

                    {/* AI Knowledge Assistant */}
                    {page === "AI Assistant" && (

                    <section
                        className="panel ai-panel"
                        id="ai-assistant"
                    >

                        <h3>AI Knowledge Assistant</h3>

                        <p className="muted">
                            Powered by Google Gemini
                        </p>

                        <p className="muted">
                            Do not enter passwords or confidential
                            information.
                        </p>

                        <form onSubmit={askAI}>

                            <label htmlFor="ai-question">
                                Describe your IT issue
                            </label>

                            <textarea
                                id="ai-question"
                                value={question}
                                onChange={e =>
                                    setQuestion(e.target.value)
                                }
                                maxLength={2000}
                                required
                                rows={4}
                                disabled={aiBusy}
                                placeholder="Describe your IT issue in detail..."
                            />

                            <div className="ai-actions">

                                <span className="muted">
                                    {question.length}/2000
                                </span>

                                <button
                                    type="submit"
                                    className="primary"
                                    disabled={
                                        aiBusy || !question.trim()
                                    }
                                >
                                    {aiBusy
                                        ? "Thinking..."
                                        : "Ask AI"}
                                </button>

                                <button
                                    type="button"
                                    className="secondary"
                                    onClick={clearAI}
                                    disabled={aiBusy}
                                >
                                    Clear
                                </button>

                            </div>

                        </form>

                        {aiBusy && (
                            <div
                                className="ai-loading"
                                role="status"
                            >
                                <span className="ai-spinner" />
                                Gemini is preparing your answer...
                            </div>
                        )}

                        {answer && (
                            <div className="ai-response">

                                <h4>Assistant response</h4>

                                <ReactMarkdown
                                    remarkPlugins={[remarkGfm]}
                                    skipHtml
                                    components={{
                                        img: () => null
                                    }}
                                >
                                    {answer}
                                </ReactMarkdown>

                                <div className="ai-actions">

                                    <button
                                        type="button"
                                        className="secondary"
                                        onClick={copyAnswer}
                                    >
                                        Copy response
                                    </button>

                                    <span
                                        className="muted"
                                        role="status"
                                    >
                                        {copyStatus}
                                    </span>

                                </div>

                            </div>
                        )}

                        {question.trim() && (
                            <div className="ai-actions">

                                <button
                                    type="button"
                                    className="secondary"
                                    onClick={raiseIncident}
                                    disabled={aiBusy}
                                >
                                    <Plus size={16} />
                                    Raise incident
                                </button>

                            </div>
                        )}

                    </section>

                    )}

                    {/* Administrator panel */}

                    {user.role === "ADMIN" && page === "Technicians" && (
                        <section
                            className="panel"
                            style={{ padding: 20 }}
                        >

                            <h3>Manage technicians</h3>

                            {people
                                .filter(p => p.role === "USER")
                                .map(person => (
                                    <div key={person.id}>

                                        {person.name}{" "}

                                        <button
                                            className="secondary"
                                            onClick={() =>
                                                makeTechnician(person.id)
                                            }
                                        >
                                            Make technician
                                        </button>

                                    </div>
                                ))}

                        </section>
                    )}

                    {/* Incident list */}
                    {page === "My incidents" && (

                    <section
                        className="panel"
                        id="my-incidents"
                    >

                        <div className="panel-head">

                            <div>
                                <h3>Your incidents</h3>

                                <p className="muted">
                                    Track and manage support requests.
                                </p>
                            </div>

                            <span className="count">
                                {filtered.length} records
                            </span>

                        </div>

                        <div className="toolbar">

                            <div className="search">

                                <Search size={17} />

                                <input
                                    placeholder="Search incidents..."
                                    value={query}
                                    onChange={e =>
                                        setQuery(e.target.value)
                                    }
                                />

                            </div>

                            <select
                                value={filter}
                                onChange={e =>
                                    setFilter(e.target.value)
                                }
                            >
                                <option value="DONE">Resolved or closed</option>
                                <option value="ALL">
                                    All statuses
                                </option>
                                <option>OPEN</option>
                                <option>ASSIGNED</option>
                                <option>IN_PROGRESS</option>
                                <option>ESCALATED</option>
                                <option>RESOLVED</option>
                                <option>CLOSED</option>
                            </select>

                        </div>

                        {filtered.length === 0 ? (

                            <div className="empty">

                                <TicketIcon size={32} />

                                <h3>No incidents found</h3>

                                <p>
                                    Create an incident to get started
                                    or adjust your search.
                                </p>

                                <button
                                    className="primary"
                                    onClick={newIncident}
                                >
                                    <Plus size={16} />
                                    Create incident
                                </button>

                            </div>

                        ) : (

                            <div className="ticket-list">

                                {filtered.map(ticket => (

                                    <article
                                        className="ticket"
                                        key={ticket.id}
                                    >

                                        <div className="ticket-icon">
                                            <TicketIcon size={19} />
                                        </div>

                                        <div className="ticket-info">

                                            <div className="ticket-title">

                                                <b>{ticket.title}</b>

                                                <Status
                                                    value={ticket.status}
                                                />

                                            </div>

                                            <p>{ticket.description}</p>

                                            <div className="meta">

                                                <span>
                                                    #{String(ticket.id)
                                                        .padStart(4, "0")}
                                                </span>

                                                <span>
                                                    {ticket.category}
                                                </span>

                                                <span
                                                    className={
                                                        "priority " +
                                                        ticket.priority
                                                            .toLowerCase()
                                                    }
                                                >
                                                    {ticket.priority}
                                                    {" "}priority
                                                </span>

                                                <span>
                                                    {new Date(
                                                        ticket.createdAt
                                                    ).toLocaleDateString()}
                                                </span>

                                            </div>

                                        </div>

                                        <div className="ticket-actions">

                                            {user.role === "ADMIN" && (
                                                <select
                                                    value={
                                                        ticket.assigneeId || ""
                                                    }
                                                    onChange={e =>
                                                        assignTechnician(
                                                            ticket.id,
                                                            e.target.value
                                                        )
                                                    }
                                                >

                                                    <option
                                                        value=""
                                                        disabled
                                                    >
                                                        Assign technician
                                                    </option>

                                                    {people
                                                        .filter(p =>
                                                            p.role ===
                                                            "TECHNICIAN"
                                                        )
                                                        .map(p => (
                                                            <option
                                                                key={p.id}
                                                                value={p.id}
                                                            >
                                                                {p.name}
                                                            </option>
                                                        ))}

                                                </select>
                                            )}

                                            {(user.role !== "USER" ||
                                                ticket.status ===
                                                "RESOLVED") && (

                                                <select
                                                    aria-label="Update status"
                                                    value={ticket.status}
                                                    onChange={e =>
                                                        updateStatus(
                                                            ticket,
                                                            e.target.value
                                                        )
                                                    }
                                                >

                                                    {getStatuses(ticket)
                                                        .map(value => (
                                                            <option
                                                                key={value}
                                                            >
                                                                {value}
                                                            </option>
                                                        ))}

                                                </select>

                                            )}

                                            {user.role === "USER" &&
                                                ticket.status === "OPEN" && (

                                                <>

                                                    <button
                                                        className="icon-btn"
                                                        onClick={() =>
                                                            edit(ticket)
                                                        }
                                                    >
                                                        Edit
                                                    </button>

                                                    <button
                                                        className="icon-btn danger"
                                                        onClick={() =>
                                                            remove(ticket.id)
                                                        }
                                                    >
                                                        <Trash2 size={16} />
                                                    </button>

                                                </>

                                            )}

                                        </div>

                                    </article>

                                ))}

                            </div>

                        )}

                    </section>

                    )}

                    <footer>
                        ResolveIT · Incident management workspace
                    </footer>

                </section>

            </main>

            {/* Create and update incident form */}

            {showForm && (

                <div
                    className="modal-backdrop"
                    onMouseDown={e => {
                        if (e.target === e.currentTarget) {
                            setShowForm(false);
                        }
                    }}
                >

                    <form className="modal" onSubmit={save}>

                        <div className="modal-head">

                            <div>

                                <span className="eyebrow">
                                    INCIDENT DETAILS
                                </span>

                                <h2>
                                    {editing
                                        ? "Update incident"
                                        : "Create incident"}
                                </h2>

                            </div>

                            <button
                                type="button"
                                className="icon-btn"
                                onClick={() => setShowForm(false)}
                            >
                                ✕
                            </button>

                        </div>

                        <label>

                            Incident title

                            <input
                                required
                                maxLength={180}
                                value={draft.title}
                                onChange={e =>
                                    setDraft({
                                        ...draft,
                                        title: e.target.value
                                    })
                                }
                                placeholder="e.g. Unable to connect to VPN"
                            />

                        </label>

                        <label>

                            Description

                            <textarea
                                required
                                maxLength={3000}
                                rows={4}
                                value={draft.description}
                                onChange={e =>
                                    setDraft({
                                        ...draft,
                                        description: e.target.value
                                    })
                                }
                                placeholder="Describe the issue..."
                            />

                        </label>

                        <div className="two-col">

                            <label>

                                Category

                                <select
                                    value={draft.category}
                                    onChange={e =>
                                        setDraft({
                                            ...draft,
                                            category: e.target.value
                                        })
                                    }
                                >
                                    <option>OTHER</option>
                                    <option>NETWORK</option>
                                    <option>HARDWARE</option>
                                    <option>SOFTWARE</option>
                                    <option>ACCESS</option>
                                </select>

                            </label>

                            <label>

                                Priority

                                <select
                                    value={draft.priority}
                                    onChange={e =>
                                        setDraft({
                                            ...draft,
                                            priority: e.target.value
                                        })
                                    }
                                >
                                    <option>LOW</option>
                                    <option>MEDIUM</option>
                                    <option>HIGH</option>
                                    <option>CRITICAL</option>
                                </select>

                            </label>

                        </div>

                        <div className="modal-actions">

                            <button
                                type="button"
                                className="secondary"
                                onClick={() => setShowForm(false)}
                            >
                                Cancel
                            </button>

                            <button className="primary">

                                {editing
                                    ? "Save changes"
                                    : "Submit incident"}

                            </button>

                        </div>

                    </form>

                </div>

            )}

        </div>
    );
}

function Stat({ icon, label, value, tone, onClick }) {
    return (
        <button type="button" className="stat" onClick={onClick}>

            <div className={"stat-icon " + tone}>
                {icon}
            </div>

            <div>
                <span>{label}</span>
                <strong>{value}</strong>
            </div>

        </button>
    );
}

function Status({ value }) {
    return (
        <span className={"status " + value.toLowerCase()}>
            {value.replaceAll("_", " ")}
        </span>
    );
}

export default App;