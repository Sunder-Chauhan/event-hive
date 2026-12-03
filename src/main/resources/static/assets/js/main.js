// Mobile menu toggle
const menuToggle = document.getElementById("menuToggle");
const navLinks = document.getElementById("navLinks");
const navButtons = document.getElementById("navButtons");

if (menuToggle && navLinks && navButtons) {
    menuToggle.addEventListener("click", function () {
        const isOpen = navLinks.classList.toggle("show");
        navButtons.classList.toggle("show");
        menuToggle.setAttribute("aria-expanded", String(isOpen));
    });

    navLinks.querySelectorAll("a").forEach(function (link) {
        link.addEventListener("click", function () {
            navLinks.classList.remove("show");
            navButtons.classList.remove("show");
            menuToggle.setAttribute("aria-expanded", "false");
        });
    });
}

// Format a date string safely for display
function formatEventDate(dateString) {
    if (!dateString) {
        return "To be announced";
    }

    const date = new Date(dateString);
    if (isNaN(date.getTime())) {
        return "To be announced";
    }

    return date.toLocaleDateString("en-IN", {
        day: "numeric",
        month: "long",
        year: "numeric"
    });
}

// Return the CSS class for an event status badge
function getStatusClass(status) {
    const value = (status || "").toLowerCase();

    if (value === "ongoing") {
        return "status-ongoing";
    }
    if (value === "completed") {
        return "status-completed";
    }
    return "status-upcoming";
}

// Return the CSS class for an approval, registration, or ticket status badge
function getApprovalBadgeClass(approvalStatus) {
    const value = (approvalStatus || "").toUpperCase();
    if (value === "APPROVED" || value === "CONFIRMED" || value === "CHECKED_IN") {
        return "badge-approved";
    }
    if (value === "ISSUED") {
        return "badge-info";
    }
    if (value === "REJECTED" || value === "CANCELLED") {
        return "badge-rejected";
    }
    return "badge-pending";
}

// Format seat availability for cards and event details
function formatSeatAvailability(event) {
    if (!event.capacity) {
        return "Not specified";
    }
    const available = event.availableSeats !== null && event.availableSeats !== undefined
        ? event.availableSeats
        : event.capacity;
    if (available <= 0) {
        return "Full (0 of " + event.capacity + " left)";
    }
    return available + " of " + event.capacity + " seats left";
}

// Format event fee for display
function formatEventFee(isPaid, fee) {
    if (!isPaid || !fee || Number(fee) <= 0) {
        return "Free";
    }
    return "Rs. " + Number(fee).toFixed(2).replace(/\.00$/, "");
}

// Show a loading, empty, or error message inside a container
function showStatusMessage(container, message, isError) {
    container.innerHTML = "";
    const paragraph = document.createElement("p");
    paragraph.className = isError ? "status-message status-error" : "status-message";
    paragraph.textContent = message;
    container.appendChild(paragraph);
}

// Create a small inline SVG icon for an event card
function createCategoryIcon(category) {
    const svgNS = "http://www.w3.org/2000/svg";
    const svg = document.createElementNS(svgNS, "svg");
    svg.setAttribute("class", "icon");
    svg.setAttribute("viewBox", "0 0 24 24");
    svg.setAttribute("aria-hidden", "true");

    const value = (category || "").toLowerCase();

    if (value.includes("tech")) {
        const line1 = document.createElementNS(svgNS, "polyline");
        line1.setAttribute("points", "16 18 22 12 16 6");
        const line2 = document.createElementNS(svgNS, "polyline");
        line2.setAttribute("points", "8 6 2 12 8 18");
        svg.appendChild(line1);
        svg.appendChild(line2);
        return svg;
    }

    if (value.includes("cultural") || value.includes("festival")) {
        const star = document.createElementNS(svgNS, "polygon");
        star.setAttribute("points", "12 2 15.09 8.26 22 9.27 17 14.14 18.18 21.02 12 17.77 5.82 21.02 7 14.14 2 9.27 8.91 8.26 12 2");
        svg.appendChild(star);
        return svg;
    }

    // Default calendar icon
    const rect = document.createElementNS(svgNS, "rect");
    rect.setAttribute("x", "3");
    rect.setAttribute("y", "4");
    rect.setAttribute("width", "18");
    rect.setAttribute("height", "18");
    rect.setAttribute("rx", "2");
    const lineA = document.createElementNS(svgNS, "line");
    lineA.setAttribute("x1", "16");
    lineA.setAttribute("y1", "2");
    lineA.setAttribute("x2", "16");
    lineA.setAttribute("y2", "6");
    const lineB = document.createElementNS(svgNS, "line");
    lineB.setAttribute("x1", "8");
    lineB.setAttribute("y1", "2");
    lineB.setAttribute("x2", "8");
    lineB.setAttribute("y2", "6");
    const lineC = document.createElementNS(svgNS, "line");
    lineC.setAttribute("x1", "3");
    lineC.setAttribute("y1", "10");
    lineC.setAttribute("x2", "21");
    lineC.setAttribute("y2", "10");

    svg.appendChild(rect);
    svg.appendChild(lineA);
    svg.appendChild(lineB);
    svg.appendChild(lineC);
    return svg;
}

// Build an event card element safely using textContent
function createEventCard(event) {
    const card = document.createElement("article");
    card.className = "event-card";

    const cardTop = document.createElement("div");
    cardTop.className = "event-card-top";

    const categoryWrap = document.createElement("div");
    categoryWrap.className = "event-category-wrap";
    categoryWrap.appendChild(createCategoryIcon(event.category));

    const categoryLabel = document.createElement("span");
    categoryLabel.className = "event-category";
    categoryLabel.textContent = event.category || "General";
    categoryWrap.appendChild(categoryLabel);

    const statusBadge = document.createElement("span");
    const statusText = event.status || "Upcoming";
    statusBadge.className = "status-badge " + getStatusClass(statusText);
    statusBadge.textContent = statusText;

    cardTop.appendChild(categoryWrap);
    cardTop.appendChild(statusBadge);

    const details = document.createElement("div");
    details.className = "event-details";

    const title = document.createElement("h3");
    title.textContent = event.eventName || "Untitled Event";

    const description = document.createElement("p");
    description.textContent = event.description || "No description provided.";

    const meta = document.createElement("div");
    meta.className = "event-meta";

    const dateLine = document.createElement("p");
    const dateStrong = document.createElement("strong");
    dateStrong.textContent = "Date: ";
    dateLine.appendChild(dateStrong);
    dateLine.appendChild(document.createTextNode(formatEventDate(event.startDateTime)));

    const venueLine = document.createElement("p");
    const venueStrong = document.createElement("strong");
    venueStrong.textContent = "Venue: ";
    venueLine.appendChild(venueStrong);
    venueLine.appendChild(document.createTextNode(event.venue || "To be announced"));

    const feeLine = document.createElement("p");
    const feeStrong = document.createElement("strong");
    feeStrong.textContent = "Entry: ";
    feeLine.appendChild(feeStrong);
    feeLine.appendChild(document.createTextNode(formatEventFee(event.paid, event.fee)));

    const seatsLine = document.createElement("p");
    const seatsStrong = document.createElement("strong");
    seatsStrong.textContent = "Seats: ";
    seatsLine.appendChild(seatsStrong);
    seatsLine.appendChild(document.createTextNode(formatSeatAvailability(event)));

    meta.appendChild(dateLine);
    meta.appendChild(venueLine);
    meta.appendChild(feeLine);
    meta.appendChild(seatsLine);

    const link = document.createElement("a");
    link.className = "event-link";
    link.href = "/event-details.html?id=" + encodeURIComponent(event.id);
    link.textContent = "View Details";

    details.appendChild(title);
    details.appendChild(description);
    details.appendChild(meta);
    details.appendChild(link);

    card.appendChild(cardTop);
    card.appendChild(details);
    return card;
}

// Load featured events on the home page
async function loadFeaturedEvents() {
    const featuredGrid = document.getElementById("featuredEventsGrid");
    if (!featuredGrid) {
        return;
    }

    try {
        const response = await fetch("/api/events");
        if (!response.ok) {
            throw new Error("Unable to fetch events");
        }

        const events = await response.json();
        if (!Array.isArray(events) || events.length === 0) {
            showStatusMessage(featuredGrid, "No events are listed yet.", false);
            return;
        }

        // Show upcoming and ongoing events first, up to 3 cards
        const sortedEvents = events.slice().sort(function (a, b) {
            const rank = { ongoing: 0, upcoming: 1, completed: 2 };
            const rankA = rank[(a.status || "").toLowerCase()] ?? 3;
            const rankB = rank[(b.status || "").toLowerCase()] ?? 3;
            return rankA - rankB;
        });

        featuredGrid.innerHTML = "";
        sortedEvents.slice(0, 3).forEach(function (event) {
            featuredGrid.appendChild(createEventCard(event));
        });
    } catch (error) {
        console.error("Error loading featured events:", error);
        showStatusMessage(featuredGrid, "Unable to load events right now.", true);
    }
}

// Return the dashboard path for a user role
function getDashboardUrl(role) {
    const value = (role || "").toUpperCase();
    if (value === "ADMIN") {
        return "/admin-dashboard.html";
    }
    if (value === "ORGANIZER") {
        return "/organizer-dashboard.html";
    }
    return "/student-dashboard.html";
}

// Log out from the backend session and go to login page
async function logoutUser() {
    try {
        await fetch("/api/users/logout", { method: "POST" });
    } catch (error) {
        console.error("Logout error:", error);
    }
    window.location.href = "/login.html";
}

// Update navbar buttons if the user already has an active session
async function updateNavbarAuth() {
    if (!navButtons) {
        return;
    }

    try {
        const response = await fetch("/api/users/me");
        if (!response.ok) {
            return;
        }

        const user = await response.json();
        navButtons.innerHTML = "";

        const dashboardLink = document.createElement("a");
        dashboardLink.href = getDashboardUrl(user.role);
        dashboardLink.className = "btn btn-secondary";
        dashboardLink.textContent = "Dashboard";

        const logoutBtn = document.createElement("button");
        logoutBtn.type = "button";
        logoutBtn.className = "btn btn-primary";
        logoutBtn.textContent = "Logout";
        logoutBtn.addEventListener("click", logoutUser);

        navButtons.appendChild(dashboardLink);
        navButtons.appendChild(logoutBtn);
    } catch (error) {
        // Keep Login and Sign Up buttons if session check fails
    }
}

loadFeaturedEvents();
updateNavbarAuth();
initHeroSlideshow();
initContactForm();
initFaqHelpWidget();

// Initialize 3-slide homepage hero slideshow and load Admin-managed images/captions
async function initHeroSlideshow() {
    const slideshow = document.getElementById("heroSlideshow");
    if (!slideshow) {
        return;
    }

    const slideElements = Array.from(slideshow.querySelectorAll(".hero-slide"));
    const dotElements = Array.from(slideshow.querySelectorAll(".hero-dot"));
    const prevBtn = document.getElementById("heroSlidePrev");
    const nextBtn = document.getElementById("heroSlideNext");
    if (slideElements.length === 0) {
        return;
    }

    let currentIndex = 0;
    let autoPlayTimer = null;

    function showSlide(nextIndex) {
        currentIndex = (nextIndex + slideElements.length) % slideElements.length;
        slideElements.forEach(function (slideEl, idx) {
            const isActive = idx === currentIndex;
            slideEl.classList.toggle("active", isActive);
            slideEl.setAttribute("aria-hidden", String(!isActive));
        });
        dotElements.forEach(function (dotEl, idx) {
            const isActive = idx === currentIndex;
            dotEl.classList.toggle("active", isActive);
            dotEl.setAttribute("aria-selected", String(isActive));
        });
    }

    function stopAutoPlay() {
        if (autoPlayTimer) {
            clearInterval(autoPlayTimer);
            autoPlayTimer = null;
        }
    }

    function startAutoPlay() {
        stopAutoPlay();
        if (window.matchMedia && window.matchMedia("(prefers-reduced-motion: reduce)").matches) {
            return;
        }
        autoPlayTimer = setInterval(function () {
            showSlide(currentIndex + 1);
        }, 5500);
    }

    if (prevBtn) {
        prevBtn.addEventListener("click", function () {
            showSlide(currentIndex - 1);
            startAutoPlay();
        });
    }
    if (nextBtn) {
        nextBtn.addEventListener("click", function () {
            showSlide(currentIndex + 1);
            startAutoPlay();
        });
    }
    dotElements.forEach(function (dot) {
        dot.addEventListener("click", function () {
            const idx = Number(dot.dataset.slideIndex || 0);
            showSlide(idx);
            startAutoPlay();
        });
    });

    slideshow.addEventListener("mouseenter", stopAutoPlay);
    slideshow.addEventListener("mouseleave", startAutoPlay);
    slideshow.addEventListener("focusin", stopAutoPlay);
    slideshow.addEventListener("focusout", startAutoPlay);

    showSlide(0);
    startAutoPlay();

    try {
        const response = await fetch("/api/slides");
        if (!response.ok) {
            return;
        }
        const slides = await response.json();
        if (!Array.isArray(slides)) {
            return;
        }

        slides.forEach(function (slideData) {
            const slotEl = slideshow.querySelector('.hero-slide[data-slide-slot="' + slideData.slotNumber + '"]');
            if (!slotEl) {
                return;
            }
            const titleEl = slotEl.querySelector(".hero-slide-title");
            const subtitleEl = slotEl.querySelector(".hero-slide-subtitle");
            const bgEl = slotEl.querySelector(".hero-slide-bg");

            if (titleEl && slideData.title) {
                titleEl.textContent = slideData.title;
            }
            if (subtitleEl && slideData.subtitle) {
                subtitleEl.textContent = slideData.subtitle;
            }
            if (bgEl) {
                bgEl.innerHTML = "";
                if (slideData.hasCustomImage && slideData.imageUrl) {
                    const img = document.createElement("img");
                    img.src = slideData.imageUrl;
                    img.alt = slideData.title || ("Campus Event Slide " + slideData.slotNumber);
                    img.addEventListener("error", function () {
                        bgEl.innerHTML = "";
                    });
                    bgEl.appendChild(img);
                }
            }
        });
    } catch (error) {
        // Keep built-in default slides rendered if /api/slides fails
    }
}

// Render the EventHive FAQ help drawer cleanly across pages
function initFaqHelpWidget() {
    if (!document.body || document.getElementById("faqToggleBtn")) {
        return;
    }

    const svgNS = "http://www.w3.org/2000/svg";
    const toggleBtn = document.createElement("button");
    toggleBtn.type = "button";
    toggleBtn.id = "faqToggleBtn";
    toggleBtn.className = "faq-toggle-btn";
    toggleBtn.setAttribute("aria-expanded", "false");
    toggleBtn.setAttribute("aria-controls", "faqHelpPanel");

    const icon = document.createElementNS(svgNS, "svg");
    icon.setAttribute("class", "icon");
    icon.setAttribute("viewBox", "0 0 24 24");
    icon.setAttribute("aria-hidden", "true");
    const circle = document.createElementNS(svgNS, "circle");
    circle.setAttribute("cx", "12");
    circle.setAttribute("cy", "12");
    circle.setAttribute("r", "10");
    const path = document.createElementNS(svgNS, "path");
    path.setAttribute("d", "M9.09 9a3 3 0 0 1 5.83 1c0 2-3 3-3 3");
    const dot = document.createElementNS(svgNS, "line");
    dot.setAttribute("x1", "12");
    dot.setAttribute("y1", "17");
    dot.setAttribute("x2", "12.01");
    dot.setAttribute("y2", "17");
    icon.appendChild(circle);
    icon.appendChild(path);
    icon.appendChild(dot);

    const btnText = document.createElement("span");
    btnText.textContent = "FAQ Help";
    toggleBtn.appendChild(icon);
    toggleBtn.appendChild(btnText);

    const panel = document.createElement("aside");
    panel.id = "faqHelpPanel";
    panel.className = "faq-panel hidden";
    panel.setAttribute("aria-label", "EventHive FAQ Help");

    const header = document.createElement("div");
    header.className = "faq-panel-header";

    const titleWrap = document.createElement("div");
    const title = document.createElement("h3");
    title.textContent = "EventHive Help";
    const modeNote = document.createElement("p");
    modeNote.className = "faq-mode-note";
    modeNote.id = "faqModeNote";
    modeNote.textContent = "Answers from EventHive FAQ Database";
    titleWrap.appendChild(title);
    titleWrap.appendChild(modeNote);

    const closeBtn = document.createElement("button");
    closeBtn.type = "button";
    closeBtn.className = "faq-close-btn";
    closeBtn.setAttribute("aria-label", "Close FAQ Help");
    closeBtn.textContent = "x";

    header.appendChild(titleWrap);
    header.appendChild(closeBtn);

    const suggestionsBox = document.createElement("div");
    suggestionsBox.className = "faq-suggestions";
    suggestionsBox.id = "faqSuggestionsBox";

    const messagesBox = document.createElement("div");
    messagesBox.className = "faq-messages";
    messagesBox.id = "faqMessagesBox";

    const form = document.createElement("form");
    form.className = "faq-form";
    const input = document.createElement("input");
    input.type = "text";
    input.id = "faqQuestionInput";
    input.placeholder = "Ask about OTP, QR, payment...";
    input.setAttribute("aria-label", "Ask a help question");
    input.required = true;

    const sendBtn = document.createElement("button");
    sendBtn.type = "submit";
    sendBtn.className = "btn btn-primary btn-sm";
    sendBtn.textContent = "Ask";

    form.appendChild(input);
    form.appendChild(sendBtn);

    panel.appendChild(header);
    panel.appendChild(suggestionsBox);
    panel.appendChild(messagesBox);
    panel.appendChild(form);

    document.body.appendChild(toggleBtn);
    document.body.appendChild(panel);

    let faqsLoaded = false;

    function appendFaqMessage(text, isUser, sourceLabel) {
        const msg = document.createElement("div");
        msg.className = isUser ? "faq-msg faq-msg-user" : "faq-msg faq-msg-bot";

        if (!isUser && sourceLabel) {
            const sourceEl = document.createElement("span");
            sourceEl.className = "faq-msg-source";
            sourceEl.textContent = sourceLabel;
            msg.appendChild(sourceEl);
        }

        const bodyEl = document.createElement("p");
        bodyEl.textContent = text;
        msg.appendChild(bodyEl);

        messagesBox.appendChild(msg);
        messagesBox.scrollTop = messagesBox.scrollHeight;
    }

    async function loadStarterFaqs() {
        if (faqsLoaded) {
            return;
        }
        faqsLoaded = true;
        appendFaqMessage(
            "Ask any question about EventHive accounts, registrations, payments, QR tickets, or approvals.",
            false,
            "Stored FAQ Knowledge Base"
        );
        try {
            const res = await fetch("/api/faqs");
            if (!res.ok) {
                return;
            }
            const data = await res.json();
            if (data.aiFallbackEnabled) {
                modeNote.textContent = "Stored FAQ Database + Optional Google AI Studio Fallback";
            }
            const faqs = Array.isArray(data.faqs) ? data.faqs : [];
            suggestionsBox.innerHTML = "";
            faqs.slice(0, 4).forEach(function (faq) {
                const chip = document.createElement("button");
                chip.type = "button";
                chip.className = "faq-chip";
                chip.textContent = faq.category || faq.question;
                chip.title = faq.question;
                chip.addEventListener("click", function () {
                    askFaqQuestion(faq.question);
                });
                suggestionsBox.appendChild(chip);
            });
        } catch (err) {
            // Keep widget usable even if starter fetch fails
        }
    }

    async function askFaqQuestion(questionText) {
        const cleaned = String(questionText || "").trim();
        if (!cleaned) {
            return;
        }
        appendFaqMessage(cleaned, true);
        sendBtn.disabled = true;
        try {
            const res = await fetch("/api/faqs/ask", {
                method: "POST",
                headers: { "Content-Type": "application/json" },
                body: JSON.stringify({ question: cleaned })
            });
            const data = await res.json();
            if (!res.ok) {
                appendFaqMessage(data.message || "Unable to look up that question right now.", false, "Help Error");
                return;
            }
            let sourceText = data.modeLabel || "Stored FAQ Knowledge Base";
            if (data.answeredFrom === "NO_MATCH") {
                sourceText = "Not Found in Stored FAQs";
            } else if (data.matchedQuestion) {
                sourceText += " (" + (data.category || "FAQ") + ")";
            }
            appendFaqMessage(data.answer || "", false, sourceText);
        } catch (err) {
            appendFaqMessage("Unable to reach the FAQ service right now.", false, "Network Error");
        } finally {
            sendBtn.disabled = false;
        }
    }

    toggleBtn.addEventListener("click", function () {
        const willOpen = panel.classList.contains("hidden");
        panel.classList.toggle("hidden");
        toggleBtn.setAttribute("aria-expanded", String(willOpen));
        if (willOpen) {
            loadStarterFaqs();
            input.focus();
        }
    });

    closeBtn.addEventListener("click", function () {
        panel.classList.add("hidden");
        toggleBtn.setAttribute("aria-expanded", "false");
    });

    form.addEventListener("submit", function (event) {
        event.preventDefault();
        const text = input.value;
        input.value = "";
        askFaqQuestion(text);
    });
}

// Handle public Contact Form submission on index.html
function initContactForm() {
    const form = document.getElementById("contactForm");
    if (!form) {
        return;
    }

    const statusBox = document.getElementById("contactFormStatus");
    const submitBtn = document.getElementById("contactSubmitBtn");

    function showContactStatus(message, isSuccess) {
        if (!statusBox) {
            return;
        }
        statusBox.textContent = message;
        statusBox.className = isSuccess ? "alert alert-success" : "alert alert-error";
    }

    form.addEventListener("submit", async function (event) {
        event.preventDefault();
        if (statusBox) {
            statusBox.className = "alert hidden";
        }

        const payload = {
            name: (document.getElementById("contactName")?.value || "").trim(),
            email: (document.getElementById("contactEmail")?.value || "").trim(),
            subject: (document.getElementById("contactSubject")?.value || "").trim(),
            message: (document.getElementById("contactMessage")?.value || "").trim()
        };

        submitBtn.disabled = true;
        submitBtn.textContent = "Sending...";

        try {
            const response = await fetch("/api/contact", {
                method: "POST",
                headers: { "Content-Type": "application/json" },
                body: JSON.stringify(payload)
            });
            const data = await response.json().catch(function () {
                return {};
            });
            if (!response.ok) {
                showContactStatus(data.message || "Unable to send your message.", false);
                return;
            }
            showContactStatus(data.message || "Message sent successfully!", true);
            form.reset();
        } catch (error) {
            showContactStatus("Unable to send message right now. Please email eventhive@mycollege.ac.in.", false);
        } finally {
            submitBtn.disabled = false;
            submitBtn.textContent = "Send Message";
        }
    });
}
