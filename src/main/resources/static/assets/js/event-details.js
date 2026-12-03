const params = new URLSearchParams(window.location.search);
const eventId = params.get("id");
const detailContainer = document.getElementById("event-detail-content");

// Format time safely for display
function formatEventTime(dateString) {
    if (!dateString) {
        return "TBA";
    }

    const date = new Date(dateString);
    if (isNaN(date.getTime())) {
        return "TBA";
    }

    return date.toLocaleTimeString("en-IN", {
        hour: "2-digit",
        minute: "2-digit"
    });
}

// Create one labelled detail block safely
function createDetailItem(label, value, isFullWidth) {
    const item = document.createElement("div");
    item.className = isFullWidth ? "detail-item detail-item-full" : "detail-item";

    const strong = document.createElement("strong");
    strong.textContent = label;

    const paragraph = document.createElement("p");
    paragraph.textContent = value;

    item.appendChild(strong);
    item.appendChild(paragraph);
    return item;
}

// Show a message inside the event registration area
function showRegistrationMessage(box, text, type) {
    box.textContent = text;
    box.className = "alert alert-" + type;
}

// Load Razorpay Checkout script only when Razorpay Test Mode is active
function loadRazorpayCheckoutScript() {
    return new Promise(function (resolve, reject) {
        if (typeof window.Razorpay === "function") {
            resolve();
            return;
        }
        const script = document.createElement("script");
        script.src = "https://checkout.razorpay.com/v1/checkout.js";
        script.onload = resolve;
        script.onerror = function () {
            reject(new Error("Unable to load Razorpay Test Checkout script."));
        };
        document.body.appendChild(script);
    });
}

// Send completed test payment details to the backend for verification
async function submitPaymentVerification(payload, msgBox, sandboxHost, payBtn, defaultLabel) {
    try {
        const res = await fetch("/api/payments/verify", {
            method: "POST",
            headers: { "Content-Type": "application/json" },
            body: JSON.stringify(payload)
        });
        const data = await res.json();
        if (!res.ok) {
            showRegistrationMessage(msgBox, data.message || "Payment verification failed.", "error");
            payBtn.disabled = false;
            payBtn.textContent = defaultLabel;
            return;
        }
        loadEventDetails();
    } catch (err) {
        showRegistrationMessage(msgBox, "Unable to verify payment right now.", "error");
        payBtn.disabled = false;
        payBtn.textContent = defaultLabel;
    }
}

// Mark dismissed or failed test payment without confirming registration
async function markPaymentFailed(orderId, msgBox, sandboxHost, payBtn, defaultLabel, failureText) {
    try {
        await fetch("/api/payments/fail", {
            method: "POST",
            headers: { "Content-Type": "application/json" },
            body: JSON.stringify({ razorpayOrderId: orderId })
        });
    } catch (err) {
        // Keep UI recovery clear even if network call fails
    }

    if (sandboxHost) {
        sandboxHost.innerHTML = "";
    }
    showRegistrationMessage(
        msgBox,
        failureText || "Test payment was not completed. Your registration is NOT confirmed.",
        "error"
    );
    payBtn.disabled = false;
    payBtn.textContent = defaultLabel;
}

// Show clearly labelled simulated test payment panel when Razorpay keys are not set locally
function renderSimulatedPaymentPanel(sandboxHost, orderData, msgBox, payBtn, defaultLabel) {
    sandboxHost.innerHTML = "";

    const box = document.createElement("div");
    box.className = "sandbox-payment-box";

    const heading = document.createElement("h3");
    heading.textContent = "Simulated Local Test Payment (No Razorpay Keys Configured)";

    const meta = document.createElement("p");
    meta.className = "sandbox-payment-meta";
    meta.textContent = "Order Ref: " + orderData.providerOrderId + " | Test Amount: Rs. " + orderData.amount;

    const note = document.createElement("p");
    note.className = "sandbox-payment-note";
    note.textContent = "This local sandbox tests order creation and backend verification without real money, card details, or Razorpay servers.";

    const actions = document.createElement("div");
    actions.className = "detail-actions";

    const successBtn = document.createElement("button");
    successBtn.type = "button";
    successBtn.className = "btn btn-success";
    successBtn.textContent = "Simulate Payment Success";
    successBtn.addEventListener("click", function () {
        successBtn.disabled = true;
        failBtn.disabled = true;
        successBtn.textContent = "Verifying...";
        submitPaymentVerification(
            {
                razorpayOrderId: orderData.providerOrderId,
                razorpaySignature: "SIMULATED_LOCAL"
            },
            msgBox,
            sandboxHost,
            payBtn,
            defaultLabel
        );
    });

    const failBtn = document.createElement("button");
    failBtn.type = "button";
    failBtn.className = "btn btn-danger";
    failBtn.textContent = "Simulate Payment Failure";
    failBtn.addEventListener("click", function () {
        successBtn.disabled = true;
        failBtn.disabled = true;
        markPaymentFailed(
            orderData.providerOrderId,
            msgBox,
            sandboxHost,
            payBtn,
            defaultLabel,
            "Simulated test payment failed. Your registration is NOT confirmed."
        );
    });

    actions.appendChild(successBtn);
    actions.appendChild(failBtn);

    box.appendChild(heading);
    box.appendChild(meta);
    box.appendChild(note);
    box.appendChild(actions);
    sandboxHost.appendChild(box);
}

// Create backend order and open Razorpay Test Checkout or Simulated Local sandbox
async function startPaidCheckout(event, msgBox, sandboxHost, payBtn, defaultLabel) {
    payBtn.disabled = true;
    payBtn.textContent = "Creating test order...";

    try {
        const orderRes = await fetch("/api/payments/create-order", {
            method: "POST",
            headers: { "Content-Type": "application/json" },
            body: JSON.stringify({ eventId: event.id })
        });
        const orderData = await orderRes.json();
        if (!orderRes.ok) {
            showRegistrationMessage(msgBox, orderData.message || "Unable to create payment order.", "error");
            payBtn.disabled = false;
            payBtn.textContent = defaultLabel;
            return;
        }

        if (orderData.mode === "RAZORPAY_TEST") {
            payBtn.textContent = "Opening Razorpay Test Mode...";
            await loadRazorpayCheckoutScript();

            const options = {
                key: orderData.keyId,
                amount: orderData.amountInPaise,
                currency: orderData.currency || "INR",
                name: "EventHive (Test Mode)",
                description: (orderData.eventName || "Campus Event") + " - Test Registration",
                order_id: orderData.providerOrderId,
                prefill: {
                    name: orderData.studentName || "",
                    email: orderData.studentEmail || ""
                },
                theme: {
                    color: "#243B64"
                },
                handler: function (response) {
                    submitPaymentVerification(
                        {
                            razorpayOrderId: response.razorpay_order_id,
                            razorpayPaymentId: response.razorpay_payment_id,
                            razorpaySignature: response.razorpay_signature
                        },
                        msgBox,
                        sandboxHost,
                        payBtn,
                        defaultLabel
                    );
                },
                modal: {
                    ondismiss: function () {
                        markPaymentFailed(
                            orderData.providerOrderId,
                            msgBox,
                            sandboxHost,
                            payBtn,
                            defaultLabel,
                            "Razorpay test checkout was closed. Your registration is NOT confirmed."
                        );
                    }
                }
            };

            const rzp = new window.Razorpay(options);
            rzp.on("payment.failed", function () {
                markPaymentFailed(
                    orderData.providerOrderId,
                    msgBox,
                    sandboxHost,
                    payBtn,
                    defaultLabel,
                    "Razorpay test payment failed. Your registration is NOT confirmed."
                );
            });
            rzp.open();
        } else {
            showRegistrationMessage(
                msgBox,
                "Test order created in Simulated Local mode (Razorpay keys are not set).",
                "info"
            );
            payBtn.textContent = "Simulated Checkout Open";
            renderSimulatedPaymentPanel(sandboxHost, orderData, msgBox, payBtn, defaultLabel);
        }
    } catch (err) {
        showRegistrationMessage(msgBox, err.message || "Unable to start test payment checkout right now.", "error");
        payBtn.disabled = false;
        payBtn.textContent = defaultLabel;
    }
}

// Build registration or cancellation controls based on session and event rules
async function renderRegistrationSection(event, actionContainer) {
    actionContainer.innerHTML = "";

    const msgBox = document.createElement("div");
    msgBox.className = "alert hidden";
    msgBox.setAttribute("role", "alert");
    actionContainer.appendChild(msgBox);

    const buttonsRow = document.createElement("div");
    buttonsRow.className = "detail-actions";
    actionContainer.appendChild(buttonsRow);

    const backLink = document.createElement("a");
    backLink.href = "events.html";
    backLink.className = "btn btn-secondary";
    backLink.textContent = "Back to All Events";

    try {
        const meRes = await fetch("/api/users/me");
        if (!meRes.ok) {
            showRegistrationMessage(msgBox, "Log in as a student to register for this event.", "info");
            const loginLink = document.createElement("a");
            loginLink.href = "login.html";
            loginLink.className = "btn btn-primary";
            loginLink.textContent = "Login to Register";
            buttonsRow.appendChild(loginLink);
            buttonsRow.appendChild(backLink);
            return;
        }

        const user = await meRes.json();
        if ((user.role || "").toUpperCase() !== "STUDENT") {
            showRegistrationMessage(msgBox, "Only student accounts can register for events.", "info");
            buttonsRow.appendChild(backLink);
            return;
        }

        const myRegRes = await fetch("/api/registrations/my");
        const myRegs = myRegRes.ok ? await myRegRes.json() : [];
        const existing = myRegs.find(function (reg) {
            return String(reg.eventId) === String(event.id)
                && (reg.status || "").toUpperCase() === "CONFIRMED";
        });
        const pendingReg = myRegs.find(function (reg) {
            return String(reg.eventId) === String(event.id)
                && (reg.status || "").toUpperCase() === "PENDING_PAYMENT";
        });

        if (existing) {
            let confirmedText = "You are registered for this event.";
            if (existing.paid && existing.paymentStatus) {
                const modeLabel = existing.paymentMode === "SIMULATED_LOCAL" ? "Simulated Local Test Payment" : "Razorpay Test Payment";
                confirmedText += " (" + modeLabel + ": " + existing.paymentStatus + ")";
            }
            if (existing.ticketCode) {
                confirmedText += " Ticket: " + existing.ticketCode + " [" + (existing.ticketStatus || "ISSUED") + "].";
            }
            showRegistrationMessage(msgBox, confirmedText, "success");

            const qrPreviewHost = document.createElement("div");
            actionContainer.insertBefore(qrPreviewHost, buttonsRow);

            if (existing.qrImageUrl) {
                const viewQrBtn = document.createElement("button");
                viewQrBtn.type = "button";
                viewQrBtn.className = "btn btn-primary";
                viewQrBtn.textContent = "View QR Ticket";
                viewQrBtn.addEventListener("click", function () {
                    if (qrPreviewHost.childElementCount > 0) {
                        qrPreviewHost.innerHTML = "";
                        viewQrBtn.textContent = "View QR Ticket";
                        return;
                    }
                    const box = document.createElement("div");
                    box.className = "sandbox-payment-box";

                    const heading = document.createElement("h3");
                    heading.textContent = "Entry QR Ticket (" + (existing.ticketCode || "") + ")";

                    const img = document.createElement("img");
                    img.src = existing.qrImageUrl + "?t=" + Date.now();
                    img.alt = "Event Entry QR Code";
                    img.style.width = "200px";
                    img.style.height = "200px";
                    img.style.display = "block";
                    img.style.margin = "10px 0";

                    const dlLink = document.createElement("a");
                    dlLink.href = existing.qrImageUrl;
                    dlLink.download = "eventhive-ticket-" + (existing.ticketCode || existing.id) + ".png";
                    dlLink.className = "btn btn-secondary btn-sm";
                    dlLink.textContent = "Download QR PNG";

                    box.appendChild(heading);
                    box.appendChild(img);
                    box.appendChild(dlLink);
                    qrPreviewHost.appendChild(box);
                    viewQrBtn.textContent = "Hide QR Ticket";
                });
                buttonsRow.appendChild(viewQrBtn);
            }

            const isCheckedIn = (existing.ticketStatus || "").toUpperCase() === "CHECKED_IN";
            const hasStarted = event.startDateTime && new Date() >= new Date(event.startDateTime);
            const cancelBtn = document.createElement("button");
            cancelBtn.type = "button";
            cancelBtn.className = "btn btn-danger";
            if (isCheckedIn) {
                cancelBtn.textContent = "Checked In";
                cancelBtn.disabled = true;
            } else {
                cancelBtn.textContent = hasStarted ? "Event Already Started" : "Cancel Registration";
                cancelBtn.disabled = Boolean(hasStarted);
            }

            if (!isCheckedIn && !hasStarted) {
                cancelBtn.addEventListener("click", async function () {
                    if (!window.confirm("Are you sure you want to cancel your registration?")) {
                        return;
                    }
                    cancelBtn.disabled = true;
                    try {
                        const res = await fetch("/api/registrations/" + encodeURIComponent(existing.id), {
                            method: "DELETE"
                        });
                        const data = await res.json();
                        if (!res.ok) {
                            showRegistrationMessage(msgBox, data.message || "Unable to cancel registration.", "error");
                            cancelBtn.disabled = false;
                            return;
                        }
                        loadEventDetails();
                    } catch (err) {
                        showRegistrationMessage(msgBox, "Unable to cancel registration right now.", "error");
                        cancelBtn.disabled = false;
                    }
                });
            }

            const dashLink = document.createElement("a");
            dashLink.href = "student-dashboard.html";
            dashLink.className = "btn btn-secondary";
            dashLink.textContent = "My Registrations";

            buttonsRow.appendChild(cancelBtn);
            buttonsRow.appendChild(dashLink);
            buttonsRow.appendChild(backLink);
            return;
        }

        const now = new Date();
        const isCompleted = (event.status || "").toLowerCase() === "completed";
        const deadlinePassed = event.registrationDeadline && now > new Date(event.registrationDeadline);
        const isFull = event.availableSeats !== null && event.availableSeats !== undefined && event.availableSeats <= 0;

        if (isCompleted) {
            showRegistrationMessage(msgBox, "Registration is closed because this event has already ended.", "info");
            buttonsRow.appendChild(backLink);
            return;
        }

        if (deadlinePassed) {
            showRegistrationMessage(msgBox, "Registration Closed: the deadline for this event has passed.", "info");
            buttonsRow.appendChild(backLink);
            return;
        }

        if (isFull) {
            showRegistrationMessage(msgBox, "Event Full: no seats are left for this event.", "error");
            buttonsRow.appendChild(backLink);
            return;
        }

        if (event.paid) {
            const sandboxHost = document.createElement("div");
            actionContainer.insertBefore(sandboxHost, buttonsRow);

            const defaultPayLabel = pendingReg
                ? "Retry Test Payment (" + formatEventFee(event.paid, event.fee) + ")"
                : "Proceed to Test Payment (" + formatEventFee(event.paid, event.fee) + ")";

            if (pendingReg) {
                const pendingNote = pendingReg.paymentStatus === "FAILED"
                    ? "Your previous test payment attempt failed. Your seat is not confirmed until test payment succeeds."
                    : "Your registration is waiting for test payment confirmation.";
                showRegistrationMessage(msgBox, pendingNote, pendingReg.paymentStatus === "FAILED" ? "error" : "info");
            } else {
                showRegistrationMessage(
                    msgBox,
                    "This is a paid event (" + formatEventFee(event.paid, event.fee) + "). Seats are confirmed only after backend test payment verification.",
                    "info"
                );
            }

            const payBtn = document.createElement("button");
            payBtn.type = "button";
            payBtn.className = "btn btn-primary";
            payBtn.textContent = defaultPayLabel;
            payBtn.addEventListener("click", function () {
                startPaidCheckout(event, msgBox, sandboxHost, payBtn, defaultPayLabel);
            });

            buttonsRow.appendChild(payBtn);

            if (pendingReg) {
                const cancelPendingBtn = document.createElement("button");
                cancelPendingBtn.type = "button";
                cancelPendingBtn.className = "btn btn-danger";
                cancelPendingBtn.textContent = "Cancel Pending Registration";
                cancelPendingBtn.addEventListener("click", async function () {
                    cancelPendingBtn.disabled = true;
                    try {
                        const res = await fetch("/api/registrations/" + encodeURIComponent(pendingReg.id), {
                            method: "DELETE"
                        });
                        const data = await res.json();
                        if (!res.ok) {
                            showRegistrationMessage(msgBox, data.message || "Unable to cancel pending registration.", "error");
                            cancelPendingBtn.disabled = false;
                            return;
                        }
                        loadEventDetails();
                    } catch (err) {
                        showRegistrationMessage(msgBox, "Unable to cancel right now.", "error");
                        cancelPendingBtn.disabled = false;
                    }
                });
                buttonsRow.appendChild(cancelPendingBtn);
            }

            buttonsRow.appendChild(backLink);
            return;
        }

        const registerBtn = document.createElement("button");
        registerBtn.type = "button";
        registerBtn.className = "btn btn-primary";
        registerBtn.textContent = "Register for Event";
        registerBtn.addEventListener("click", async function () {
            registerBtn.disabled = true;
            registerBtn.textContent = "Registering...";
            try {
                const res = await fetch("/api/events/" + encodeURIComponent(event.id) + "/registrations", {
                    method: "POST"
                });
                const data = await res.json();
                if (!res.ok) {
                    showRegistrationMessage(msgBox, data.message || "Unable to register.", "error");
                    registerBtn.disabled = false;
                    registerBtn.textContent = "Register for Event";
                    return;
                }
                loadEventDetails();
            } catch (err) {
                showRegistrationMessage(msgBox, "Unable to register right now. Please try again.", "error");
                registerBtn.disabled = false;
                registerBtn.textContent = "Register for Event";
            }
        });

        buttonsRow.appendChild(registerBtn);
        buttonsRow.appendChild(backLink);
    } catch (error) {
        buttonsRow.appendChild(backLink);
    }
}

// Get details of this event from the backend
async function loadEventDetails() {
    if (!eventId) {
        showStatusMessage(detailContainer, "No event ID was provided.", true);
        return;
    }

    try {
        const response = await fetch("/api/events/" + encodeURIComponent(eventId));

        if (!response.ok) {
            throw new Error("Event not found");
        }

        const event = await response.json();
        const eventName = event.eventName || "Event Details";
        document.title = eventName + " - EventHive";

        const card = document.createElement("div");
        card.className = "event-detail-card";

        const heading = document.createElement("div");
        heading.className = "event-detail-heading";

        const categorySpan = document.createElement("span");
        categorySpan.className = "section-tag";
        categorySpan.textContent = event.category || "General";

        const title = document.createElement("h1");
        title.textContent = eventName;

        const statusText = event.status || "Upcoming";
        const statusBadge = document.createElement("span");
        statusBadge.className = "status-badge " + getStatusClass(statusText);
        statusBadge.textContent = statusText;

        heading.appendChild(categorySpan);
        heading.appendChild(title);
        heading.appendChild(statusBadge);

        const infoGrid = document.createElement("div");
        infoGrid.className = "event-detail-info";

        const timeRange = formatEventTime(event.startDateTime) + " - " + formatEventTime(event.endDateTime);

        infoGrid.appendChild(createDetailItem("About the Event", event.description || "No description provided.", true));
        infoGrid.appendChild(createDetailItem("Date", formatEventDate(event.startDateTime), false));
        infoGrid.appendChild(createDetailItem("Time", timeRange, false));
        infoGrid.appendChild(createDetailItem("Venue", event.venue || "To be announced", false));
        infoGrid.appendChild(createDetailItem("Organized By", event.organizerName || "Campus Organizer", false));
        infoGrid.appendChild(createDetailItem("Registration Deadline", formatEventDate(event.registrationDeadline), false));
        infoGrid.appendChild(createDetailItem("Available Seats", formatSeatAvailability(event), false));
        infoGrid.appendChild(createDetailItem("Entry Fee", formatEventFee(event.paid, event.fee), false));

        const registrationSection = document.createElement("div");
        registrationSection.id = "registrationActionBox";

        const gallerySection = document.createElement("div");
        gallerySection.id = "eventGallerySection";
        gallerySection.className = "gallery-section";

        card.appendChild(heading);
        card.appendChild(infoGrid);
        card.appendChild(registrationSection);
        card.appendChild(gallerySection);

        detailContainer.innerHTML = "";
        detailContainer.appendChild(card);

        await Promise.all([
            renderRegistrationSection(event, registrationSection),
            renderEventGallerySection(event, gallerySection)
        ]);
    } catch (error) {
        console.error("Error loading event details:", error);
        showStatusMessage(detailContainer, "Unable to load event details. The event may not exist.", true);
    }
}

async function renderEventGallerySection(event, container) {
    const header = document.createElement("div");
    header.className = "gallery-section-header";

    const heading = document.createElement("h2");
    heading.textContent = "Event Photos & Videos";

    const fullGalleryLink = document.createElement("a");
    fullGalleryLink.className = "text-link";
    fullGalleryLink.href = "/gallery.html?eventId=" + encodeURIComponent(event.id);
    fullGalleryLink.textContent = "Open in Event Gallery";

    header.appendChild(heading);
    header.appendChild(fullGalleryLink);

    const grid = document.createElement("div");
    grid.className = "gallery-grid";

    container.innerHTML = "";
    container.appendChild(header);
    container.appendChild(grid);

    try {
        const res = await fetch("/api/gallery?eventId=" + encodeURIComponent(event.id));
        if (!res.ok) {
            showStatusMessage(grid, "Unable to load event media right now.", true);
            return;
        }
        const items = await res.json();
        if (!Array.isArray(items) || items.length === 0) {
            showStatusMessage(grid, "No photos or videos have been uploaded for this event yet.", false);
            return;
        }

        grid.innerHTML = "";
        items.forEach(function (item, index) {
            grid.appendChild(createGalleryCard(item, index, items, {}));
        });
    } catch (err) {
        showStatusMessage(grid, "Unable to load event media right now.", true);
    }
}

loadEventDetails();
