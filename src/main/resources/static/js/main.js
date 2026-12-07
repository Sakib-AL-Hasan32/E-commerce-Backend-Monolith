// =========================================================
// E-Shop frontend scripts (plain JavaScript, no framework)
// =========================================================

const prefersReducedMotion = window.matchMedia("(prefers-reduced-motion: reduce)").matches;

document.addEventListener("DOMContentLoaded", () => {
    setupStickyHeader();
    setupMobileMenu();
    setupDepartmentMenu();
    setupSlider();
    setupScrollReveal();
    setupProductFilter();
    setupWishlist();
    setupAddToCart();
    setupCountdown();
    setupBackToTop();
    setupNewsletterForm();
});

// ---------- Header ----------

// Adds a shadow and shrinks the header once the page is scrolled.
function setupStickyHeader() {
    const header = document.querySelector("[data-sticky-header]");
    if (!header) return;

    const update = () => header.classList.toggle("is-scrolled", window.scrollY > 40);
    update();
    window.addEventListener("scroll", update, { passive: true });
}

// Opens / closes the main navigation on small screens.
function setupMobileMenu() {
    const toggle = document.querySelector(".nav-toggle");
    const nav = document.getElementById("main-nav");
    if (!toggle || !nav) return;

    toggle.addEventListener("click", () => {
        const isOpen = nav.classList.toggle("is-open");
        toggle.setAttribute("aria-expanded", String(isOpen));
    });
}

// "All Departments" dropdown: opens on click, closes on outside click or Escape.
function setupDepartmentMenu() {
    const menu = document.querySelector("[data-dept-menu]");
    if (!menu) return;
    const button = menu.querySelector("button");

    const setOpen = (open) => {
        menu.classList.toggle("is-open", open);
        button.setAttribute("aria-expanded", String(open));
    };

    button.addEventListener("click", (event) => {
        event.stopPropagation();
        setOpen(!menu.classList.contains("is-open"));
    });

    document.addEventListener("click", (event) => {
        if (!menu.contains(event.target)) setOpen(false);
    });

    document.addEventListener("keydown", (event) => {
        if (event.key === "Escape") setOpen(false);
    });
}

// ---------- Hero slider ----------

// Auto-playing slider with arrows, dots (with progress), pause on hover and swipe.
function setupSlider() {
    const slider = document.querySelector("[data-slider]");
    if (!slider) return;

    const slides = [...slider.querySelectorAll(".slide")];
    const dotsBox = slider.querySelector("[data-slider-dots]");
    const duration = 6000;
    let current = 0;
    let timer = null;

    slider.style.setProperty("--slide-duration", `${duration}ms`);

    const dots = slides.map((_, index) => {
        const dot = document.createElement("button");
        dot.type = "button";
        dot.className = "slider__dot";
        dot.setAttribute("aria-label", `Go to slide ${index + 1}`);
        dot.addEventListener("click", () => goTo(index));
        dotsBox.appendChild(dot);
        return dot;
    });

    function goTo(index) {
        slides[current].classList.remove("is-active");
        dots[current].classList.remove("is-active");

        current = (index + slides.length) % slides.length;

        slides[current].classList.add("is-active");
        // Re-trigger the dot progress animation
        void dots[current].offsetWidth;
        dots[current].classList.add("is-active");
        restart();
    }

    function restart() {
        clearInterval(timer);
        if (!prefersReducedMotion) {
            timer = setInterval(() => goTo(current + 1), duration);
        }
    }

    slider.querySelector("[data-slider-next]").addEventListener("click", () => goTo(current + 1));
    slider.querySelector("[data-slider-prev]").addEventListener("click", () => goTo(current - 1));

    slider.addEventListener("mouseenter", () => {
        clearInterval(timer);
        slider.classList.add("is-paused");
    });
    slider.addEventListener("mouseleave", () => {
        slider.classList.remove("is-paused");
        goTo(current);
    });

    // Swipe on touch screens
    let startX = 0;
    slider.addEventListener("touchstart", (event) => {
        startX = event.touches[0].clientX;
    }, { passive: true });
    slider.addEventListener("touchend", (event) => {
        const diff = event.changedTouches[0].clientX - startX;
        if (Math.abs(diff) > 50) goTo(current + (diff < 0 ? 1 : -1));
    });

    dots[0].classList.add("is-active");
    restart();
}

// ---------- Scroll reveal ----------

// Elements with data-reveal fade/slide in when they enter the screen.
// Items inside data-reveal-group appear one after another.
function setupScrollReveal() {
    const items = document.querySelectorAll("[data-reveal]");
    if (!items.length) return;

    document.querySelectorAll("[data-reveal-group]").forEach((group) => {
        group.querySelectorAll("[data-reveal]").forEach((item, index) => {
            item.style.setProperty("--reveal-delay", `${index * 0.08}s`);
        });
    });

    const finish = (element) => {
        // Hand control back to the normal CSS (hover effects etc.)
        element.removeAttribute("data-reveal");
        element.classList.remove("is-visible");
        element.style.removeProperty("--reveal-delay");
    };

    if (prefersReducedMotion || !("IntersectionObserver" in window)) {
        items.forEach(finish);
        return;
    }

    const observer = new IntersectionObserver((entries) => {
        entries.forEach((entry) => {
            if (!entry.isIntersecting) return;
            const element = entry.target;
            element.classList.add("is-visible");
            observer.unobserve(element);

            const delay = parseFloat(element.style.getPropertyValue("--reveal-delay")) || 0;
            setTimeout(() => finish(element), 900 + delay * 1000);
        });
    }, { threshold: 0.12, rootMargin: "0px 0px -40px 0px" });

    items.forEach((item) => observer.observe(item));
}

// ---------- Products ----------

// Filter pills: hide/show product cards by category with a fade + scale.
function setupProductFilter() {
    const group = document.querySelector("[data-filter-group]");
    const grid = document.querySelector("[data-filter-items]");
    if (!group || !grid) return;

    const cards = [...grid.querySelectorAll("[data-category]")];

    group.addEventListener("click", (event) => {
        const pill = event.target.closest("[data-filter]");
        if (!pill || pill.classList.contains("is-active")) return;

        group.querySelectorAll("[data-filter]").forEach((p) => p.classList.toggle("is-active", p === pill));
        const filter = pill.dataset.filter;

        // 1. Fade out every visible card
        cards.forEach((card) => card.classList.add("is-leaving"));

        // 2. Swap which cards are shown, then fade the matching ones back in
        setTimeout(() => {
            cards.forEach((card) => {
                const match = filter === "all" || card.dataset.category === filter;
                card.classList.toggle("is-hidden", !match);
            });
            // Short pause so the browser applies "display" before fading back in
            setTimeout(() => {
                cards.forEach((card) => card.classList.remove("is-leaving"));
            }, 30);
        }, 300);
    });
}

// Heart button toggles with a pop animation.
function setupWishlist() {
    const counter = document.querySelector("[data-wish-count]");

    document.querySelectorAll("[data-wish]").forEach((button) => {
        button.addEventListener("click", () => {
            const active = button.classList.toggle("is-active");
            button.querySelector("use").setAttribute("href", active ? "#icon-heart-fill" : "#icon-heart");

            button.classList.remove("pop");
            void button.offsetWidth;
            button.classList.add("pop");

            if (counter) {
                counter.textContent = String(Math.max(0, Number(counter.textContent) + (active ? 1 : -1)));
                bump(counter);
            }
            showToast(active ? "Added to wishlist" : "Removed from wishlist");
        });
    });
}

// Demo cart: the product image flies to the cart icon and the counter updates.
// Not connected to the cart API yet, so it resets when the page reloads.
function setupAddToCart() {
    const target = document.querySelector("[data-cart-target] .header-action__icon");
    const countEl = document.querySelector("[data-cart-count]");
    const totalEl = document.querySelector("[data-cart-total]");
    let count = 0;
    let total = 0;

    document.querySelectorAll("[data-add-to-cart]").forEach((button) => {
        button.addEventListener("click", () => {
            const card = button.closest(".product-card");
            const img = card ? card.querySelector("img") : null;

            const update = () => {
                count += 1;
                total += Number(button.dataset.price || 0);
                if (countEl) {
                    countEl.textContent = String(count);
                    bump(countEl);
                }
                if (totalEl) totalEl.textContent = `৳${total.toLocaleString("en-US")}`;
            };

            if (img && target && !prefersReducedMotion) {
                flyToCart(img, target, update);
            } else {
                update();
            }

            button.classList.add("is-added");
            setTimeout(() => button.classList.remove("is-added"), 1200);
            showToast("Added to cart");
        });
    });
}

function flyToCart(img, target, onDone) {
    const from = img.getBoundingClientRect();
    const to = target.getBoundingClientRect();
    const dot = document.createElement("span");
    dot.className = "fly-dot";
    dot.style.backgroundImage = `url("${img.currentSrc || img.src}")`;
    dot.style.left = `${from.left + from.width / 2 - 28}px`;
    dot.style.top = `${from.top + from.height / 2 - 28}px`;
    document.body.appendChild(dot);

    const dx = to.left + to.width / 2 - (from.left + from.width / 2);
    const dy = to.top + to.height / 2 - (from.top + from.height / 2);

    const animation = dot.animate([
        { transform: "translate(0, 0) scale(1.3)", opacity: 1 },
        { transform: `translate(${dx * 0.5}px, ${dy * 0.5 - 80}px) scale(0.9)`, opacity: 1, offset: 0.6 },
        { transform: `translate(${dx}px, ${dy}px) scale(0.25)`, opacity: 0.6 }
    ], { duration: 800, easing: "cubic-bezier(0.5, 0, 0.3, 1)" });

    // Finish once, either when the animation ends or after a safety timeout
    let finished = false;
    const finish = () => {
        if (finished) return;
        finished = true;
        dot.remove();
        onDone();
    };
    animation.onfinish = finish;
    setTimeout(finish, 1000);
}

function bump(element) {
    element.classList.remove("bump");
    void element.offsetWidth;
    element.classList.add("bump");
}

// ---------- Deal countdown ----------

// Counts down to midnight (the "deal of the day" ends at the end of the day).
function setupCountdown() {
    const box = document.querySelector("[data-countdown]");
    if (!box) return;

    const parts = {
        hours: box.querySelector("[data-hours]"),
        minutes: box.querySelector("[data-minutes]"),
        seconds: box.querySelector("[data-seconds]")
    };

    const set = (element, value) => {
        const text = String(value).padStart(2, "0");
        if (element.textContent === text) return;
        element.textContent = text;
        element.classList.remove("tick");
        void element.offsetWidth;
        element.classList.add("tick");
    };

    const update = () => {
        const now = new Date();
        const end = new Date(now);
        end.setHours(24, 0, 0, 0);
        const diff = Math.max(0, Math.floor((end - now) / 1000));

        set(parts.hours, Math.floor(diff / 3600));
        set(parts.minutes, Math.floor((diff % 3600) / 60));
        set(parts.seconds, diff % 60);
    };

    update();
    setInterval(update, 1000);
}

// ---------- Back to top ----------

// Shows after scrolling; the ring around it fills as the page scrolls.
function setupBackToTop() {
    const button = document.querySelector("[data-to-top]");
    if (!button) return;

    const update = () => {
        const max = document.documentElement.scrollHeight - window.innerHeight;
        const progress = max > 0 ? window.scrollY / max : 0;
        button.style.setProperty("--progress", progress.toFixed(3));
        button.classList.toggle("is-visible", window.scrollY > 500);
    };

    update();
    window.addEventListener("scroll", update, { passive: true });
    button.addEventListener("click", () => window.scrollTo({ top: 0, behavior: "smooth" }));
}

// ---------- Toast ----------

let toastTimer = null;

function showToast(message) {
    const toast = document.querySelector("[data-toast]");
    if (!toast) return;

    toast.querySelector("[data-toast-text]").textContent = message;
    toast.classList.add("is-visible");
    clearTimeout(toastTimer);
    toastTimer = setTimeout(() => toast.classList.remove("is-visible"), 2200);
}

// ---------- Newsletter ----------

// The backend has no newsletter API yet, so the form only shows a note.
function setupNewsletterForm() {
    const form = document.querySelector("[data-newsletter]");
    const note = document.querySelector("[data-newsletter-note]");
    if (!form || !note) return;

    form.addEventListener("submit", (event) => {
        event.preventDefault();
        note.textContent = "Newsletter subscription is not available yet.";
        note.hidden = false;
    });
}
