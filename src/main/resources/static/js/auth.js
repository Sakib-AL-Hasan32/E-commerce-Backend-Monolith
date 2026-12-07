// =========================================================
// E-Shop sign-in support (plain JavaScript)
//  - keeps the login tokens in the browser
//  - shows the signed-in user in the header, with a Logout menu
//  - runs the Login / Register page forms
// It only calls the existing auth API: /api/v1/auth/*
// =========================================================

const APP_BASE = document.querySelector('meta[name="app-base"]')?.content || "/";
const AUTH_API = APP_BASE + "api/v1/auth";
const AUTH_STORAGE_KEY = "eshop.auth";
const authReducedMotion = window.matchMedia("(prefers-reduced-motion: reduce)").matches;

// ---------- Token storage ----------

const AuthStore = {
    get() {
        try {
            const saved = JSON.parse(localStorage.getItem(AUTH_STORAGE_KEY));
            return saved && saved.accessToken && saved.refreshToken ? saved : null;
        } catch {
            return null;
        }
    },
    save(data) {
        try {
            localStorage.setItem(AUTH_STORAGE_KEY, JSON.stringify(data));
        } catch {
            // Storage blocked (private mode etc.): the user stays signed in for this page only
        }
    },
    clear() {
        try {
            localStorage.removeItem(AUTH_STORAGE_KEY);
        } catch {
            // nothing to clear
        }
    }
};

// ---------- API helpers ----------

// Sends JSON and returns { ok, status, body }. Never throws for HTTP errors.
async function postJson(url, payload, headers = {}) {
    const response = await fetch(url, {
        method: "POST",
        headers: { "Content-Type": "application/json", ...headers },
        body: JSON.stringify(payload)
    });
    let body = null;
    try {
        body = await response.json();
    } catch {
        // empty or non-JSON body
    }
    return { ok: response.ok, status: response.status, body };
}

// For later pages: fetch with the access token, refreshing it once if it has expired.
async function authFetch(url, options = {}) {
    const send = () => {
        const auth = AuthStore.get();
        const headers = { ...(options.headers || {}) };
        if (auth) headers.Authorization = "Bearer " + auth.accessToken;
        return fetch(url, { ...options, headers });
    };

    let response = await send();
    if ((response.status === 401 || response.status === 403) && await refreshTokens()) {
        response = await send();
    }
    return response;
}

async function refreshTokens() {
    const auth = AuthStore.get();
    if (!auth) return false;
    try {
        const result = await postJson(AUTH_API + "/refresh", {
            refreshToken: auth.refreshToken,
            accessToken: auth.accessToken
        });
        if (!result.ok || !result.body?.data) return false;
        AuthStore.save({ ...auth, ...result.body.data });
        return true;
    } catch {
        return false;
    }
}

async function logout() {
    const auth = AuthStore.get();
    if (auth) {
        try {
            await postJson(AUTH_API + "/logout", { refreshToken: auth.refreshToken }, {
                Authorization: "Bearer " + auth.accessToken
            });
        } catch {
            // Server not reachable: still sign out on this browser
        }
    }
    AuthStore.clear();
    updateAccountUi();
    window.showToast?.("You have been logged out");
}

// ---------- Header account area ----------

document.addEventListener("DOMContentLoaded", () => {
    setupAccountMenu();
    setupAuthPage();
    updateAccountUi();

    document.querySelectorAll("[data-logout]").forEach((button) => {
        button.addEventListener("click", async () => {
            button.disabled = true;
            await logout();
            button.disabled = false;
        });
    });

    // Keep every open tab in sync when the user signs in or out in another tab
    window.addEventListener("storage", (event) => {
        if (event.key === AUTH_STORAGE_KEY) updateAccountUi();
    });
});

function updateAccountUi() {
    const auth = AuthStore.get();
    const account = document.querySelector("[data-account]");

    if (account) {
        const avatar = account.querySelector("[data-account-avatar]");
        account.classList.toggle("is-signed-in", Boolean(auth));
        account.querySelector("[data-account-greeting]").textContent = auth ? "Hello," : "Sign in";
        account.querySelector("[data-account-name]").textContent = auth ? auth.username : "Account";
        account.querySelector("[data-account-user]").textContent = auth ? auth.username : "";

        if (!avatar.dataset.icon) avatar.dataset.icon = avatar.innerHTML;
        if (auth) {
            avatar.textContent = auth.username.charAt(0);
        } else {
            avatar.innerHTML = avatar.dataset.icon;
            account.querySelector("[data-account-menu]").hidden = true;
        }
    }

    // On the Login / Register page, swap the forms for a "you're signed in" card
    const page = document.querySelector("[data-auth-page]");
    if (page) {
        const signed = page.querySelector("[data-auth-signed]");
        const tabs = page.querySelector(".auth-tabs");
        if (auth) {
            page.querySelectorAll("[data-auth-form]").forEach((form) => setActive(form, false));
            setTabsVisible(tabs, false);
            hideAlert(page);
            setActive(signed, true);
            signed.querySelector("[data-auth-signed-name]").textContent = auth.username;
            signed.querySelector("[data-auth-signed-avatar]").textContent = auth.username.charAt(0);
        } else if (signed.classList.contains("is-active")) {
            setActive(signed, false);
            setTabsVisible(tabs, true);
            const form = page.querySelector(`[data-auth-form="${page.dataset.mode}"]`);
            form.classList.remove("is-settled");
            setActive(form, true);
            settleLater(form);
        }
    }
}

// When signed in, the Account button opens a small menu instead of going to Login.
function setupAccountMenu() {
    const account = document.querySelector("[data-account]");
    if (!account) return;

    const link = account.querySelector("[data-account-link]");
    const menu = account.querySelector("[data-account-menu]");

    link.addEventListener("click", (event) => {
        if (!AuthStore.get()) return;
        event.preventDefault();
        menu.hidden = !menu.hidden;
    });

    document.addEventListener("click", (event) => {
        if (!account.contains(event.target)) menu.hidden = true;
    });

    document.addEventListener("keydown", (event) => {
        if (event.key === "Escape") menu.hidden = true;
    });
}

// ---------- Login / Register page ----------

function setupAuthPage() {
    const page = document.querySelector("[data-auth-page]");
    if (!page) return;

    const forms = {
        login: page.querySelector('[data-auth-form="login"]'),
        register: page.querySelector('[data-auth-form="register"]')
    };

    // Show the tab the page was opened with (/login or /register)
    const startMode = page.dataset.mode === "register" ? "register" : "login";
    applyMode(startMode);
    setActive(forms.login, startMode === "login");
    setActive(forms.register, startMode === "register");
    setActive(page.querySelector("[data-auth-signed]"), false);
    settleLater(forms[startMode]);

    page.querySelectorAll("[data-auth-tab]").forEach((button) => {
        button.addEventListener("click", () => switchMode(button.dataset.authTab));
    });

    page.querySelectorAll("[data-toggle-password]").forEach(setupPasswordToggle);
    setupStrengthMeter(page);
    setupLiveValidation(page);

    forms.login.addEventListener("submit", (event) => {
        event.preventDefault();
        handleLogin(page, forms.login);
    });

    forms.register.addEventListener("submit", (event) => {
        event.preventDefault();
        handleRegister(page, forms.register, () => switchMode("login"));
    });

    function applyMode(mode) {
        page.dataset.mode = mode;
        page.querySelectorAll(".auth-tabs__btn").forEach((tab) => {
            tab.setAttribute("aria-selected", String(tab.dataset.authTab === mode));
        });
        document.title = (mode === "register" ? "Create Account" : "Sign In") + " | E-Shop";

        // Keep the address bar in step (only on the real /login and /register routes)
        if (/\/(login|register)$/.test(location.pathname)) {
            const url = location.pathname.replace(/(login|register)$/, mode) + location.search;
            history.replaceState(null, "", url);
        }
    }

    function switchMode(mode) {
        if (mode === page.dataset.mode || AuthStore.get()) return;
        const from = forms[page.dataset.mode];
        const to = forms[mode];
        applyMode(mode);
        hideAlert(page);

        from.classList.add("is-leaving");

        setTimeout(() => {
            setActive(from, false);
            from.classList.remove("is-leaving", "is-settled");
            to.classList.remove("is-settled");
            setActive(to, true);
            settleLater(to);
            to.querySelector("input")?.focus({ preventScroll: true });
        }, authReducedMotion ? 0 : 220);
    }
}

// Shows one form and makes the others invisible and unclickable (they still keep their space).
function setActive(element, active) {
    element.classList.toggle("is-active", active);
    element.inert = !active;
}

// The tabs keep their space when hidden, so the card size stays the same when signed in.
function setTabsVisible(tabs, visible) {
    tabs.classList.toggle("is-off", !visible);
    tabs.inert = !visible;
}

// After a form has slid in, stop its entrance animation so it doesn't replay (e.g. after a shake).
function settleLater(form) {
    setTimeout(() => form.classList.add("is-settled"), authReducedMotion ? 0 : 1000);
}

async function handleLogin(page, form) {
    hideAlert(page);
    if (!validateForm(form)) return;

    const button = form.querySelector(".auth-submit");
    const payload = {
        username: form.username.value.trim(),
        password: form.password.value
    };

    setLoading(button, true);
    try {
        const result = await postJson(AUTH_API + "/login", payload);

        if (result.ok && result.body?.data) {
            const { username, roles, accessToken, refreshToken } = result.body.data;
            AuthStore.save({ username, roles, accessToken, refreshToken });
            setLoading(button, false);
            button.classList.add("is-success");
            window.showToast?.("Welcome back, " + username + "!");
            setTimeout(() => { location.href = getRedirectTarget(); }, authReducedMotion ? 300 : 1100);
            return;
        }

        setLoading(button, false);
        if (result.status === 401 || result.status === 403) {
            showAlert(page, "Incorrect username or password. Please try again.");
            shakeFields(form, ["password"]);
            form.password.select();
        } else {
            showAlert(page, readError(result) || "Sign in failed. Please try again.");
        }
    } catch {
        setLoading(button, false);
        showAlert(page, "Can't reach the server. Please check your connection and try again.");
    }
}

async function handleRegister(page, form, goToLogin) {
    hideAlert(page);
    if (!validateForm(form)) return;

    const button = form.querySelector(".auth-submit");
    const payload = {
        firstName: form.firstName.value.trim(),
        lastName: form.lastName.value.trim(),
        username: form.username.value.trim(),
        email: form.email.value.trim(),
        password: form.password.value
    };

    setLoading(button, true);
    try {
        const result = await postJson(AUTH_API + "/register", payload);
        setLoading(button, false);

        if (result.ok) {
            button.classList.add("is-success");
            setTimeout(() => {
                button.classList.remove("is-success");
                form.reset();
                updateStrength(form.querySelector("[data-strength]"), "");
                goToLogin();

                // Fill in the new username so the user only types the password
                const loginForm = page.querySelector('[data-auth-form="login"]');
                loginForm.username.value = payload.username;
                loginForm.password.value = "";
                setTimeout(() => {
                    showAlert(page, "Account created! Please sign in with your new password.", true);
                    loginForm.password.focus({ preventScroll: true });
                }, authReducedMotion ? 0 : 260);
            }, authReducedMotion ? 200 : 900);
            return;
        }

        showAlert(page, readError(result)
            || "We couldn't create your account. The username or email may already be taken.");
        shakeFields(form, ["username", "email"]);
    } catch {
        setLoading(button, false);
        showAlert(page, "Can't reach the server. Please check your connection and try again.");
    }
}

// Only allow redirects to pages on this site, e.g. /login?redirect=/cart
function getRedirectTarget() {
    const target = new URLSearchParams(location.search).get("redirect");
    if (target && target.startsWith("/") && !target.startsWith("//")) return target;
    return APP_BASE;
}

// Uses the message from the API's ProblemDetail / ApiResponse when it has one.
function readError(result) {
    const body = result.body;
    if (!body) return "";
    return body.detail || body.message || "";
}

// ---------- Form validation ----------

const EMAIL_PATTERN = /^[^\s@]+@[^\s@]+\.[^\s@]+$/;

function fieldError(form, input) {
    const value = input.value.trim();
    const label = form.querySelector(`label[for="${input.id}"]`)?.textContent || "This field";

    if (input.required && !value) return label + " is required";
    if (input.type === "email" && !EMAIL_PATTERN.test(value)) return "Enter a valid email address";
    if (input.name === "confirmPassword" && input.value !== form.password.value) return "Passwords do not match";
    return "";
}

function setFieldError(form, input, message) {
    const field = input.closest(".field");
    field.classList.toggle("is-invalid", Boolean(message));
    const error = field.querySelector(".field__error");
    if (message) error.textContent = message;
}

// Checks every field, marks the wrong ones and shakes them. Returns true when the form is valid.
function validateForm(form) {
    form.dataset.submitted = "true";
    let firstInvalid = null;

    form.querySelectorAll(".field__input").forEach((input) => {
        const message = fieldError(form, input);
        setFieldError(form, input, message);
        if (message) {
            restartAnimation(input.closest(".field"), "shake");
            firstInvalid ||= input;
        }
    });

    firstInvalid?.focus();
    return !firstInvalid;
}

// After the first submit, errors update while typing.
function setupLiveValidation(page) {
    page.querySelectorAll("[data-auth-form]").forEach((form) => {
        form.addEventListener("input", (event) => {
            const input = event.target;
            if (!input.classList.contains("field__input")) return;

            if (form.dataset.submitted || input.closest(".field").classList.contains("is-invalid")) {
                setFieldError(form, input, fieldError(form, input));
            }
            // Re-check "confirm password" when the password changes
            if (input.name === "password" && form.confirmPassword?.value) {
                setFieldError(form, form.confirmPassword, fieldError(form, form.confirmPassword));
            }
        });
    });
}

function shakeFields(form, names) {
    names.forEach((name) => {
        const field = form[name]?.closest(".field");
        if (field) restartAnimation(field, "shake");
    });
}

function restartAnimation(element, className) {
    element.classList.remove(className);
    void element.offsetWidth;
    element.classList.add(className);
    element.addEventListener("animationend", () => element.classList.remove(className), { once: true });
}

// ---------- Small form helpers ----------

function setupPasswordToggle(button) {
    const input = button.closest(".field").querySelector("input");
    const icon = button.querySelector("use");

    button.addEventListener("click", () => {
        const show = input.type === "password";
        input.type = show ? "text" : "password";
        icon.setAttribute("href", show ? "#icon-eye-off" : "#icon-eye");
        button.classList.toggle("is-on", show);
        button.setAttribute("aria-label", show ? "Hide password" : "Show password");
        input.focus({ preventScroll: true });
    });
}

function setupStrengthMeter(page) {
    const input = page.querySelector("[data-strength-input]");
    const meter = page.querySelector("[data-strength]");
    if (!input || !meter) return;
    input.addEventListener("input", () => updateStrength(meter, input.value));
}

const STRENGTH_TEXT = [
    "Use 8+ characters with letters and numbers",
    "Weak password",
    "Fair password",
    "Good password",
    "Strong password"
];

function updateStrength(meter, password) {
    let level = 0;
    if (password) {
        level = 1;
        if (password.length >= 8) level++;
        if (/[a-z]/.test(password) && /[A-Z]/.test(password)) level++;
        if (/\d/.test(password) && /[^A-Za-z0-9]/.test(password)) level++;
        if (password.length < 6) level = 1;
    }
    meter.dataset.level = String(Math.min(level, 4));
    meter.querySelector("[data-strength-text]").textContent = STRENGTH_TEXT[Math.min(level, 4)];
}

function setLoading(button, loading) {
    button.classList.toggle("is-loading", loading);
    button.disabled = loading;
}

function showAlert(page, message, success = false) {
    const alert = page.querySelector("[data-auth-alert]");
    alert.querySelector("[data-auth-alert-text]").textContent = message;
    alert.querySelector("use").setAttribute("href", success ? "#icon-check" : "#icon-alert");
    alert.classList.toggle("auth-alert--success", success);
    // Hide and show again so the slide-in animation replays for every new message
    alert.hidden = true;
    void alert.offsetWidth;
    alert.hidden = false;
}

function hideAlert(page) {
    const alert = page.querySelector("[data-auth-alert]");
    if (alert) alert.hidden = true;
}
