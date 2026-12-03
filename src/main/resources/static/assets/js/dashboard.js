let currentUser = null;
let organizerEvents = [];
let adminEvents = [];
let selectedApprovalFilter = "all";
let qrScannerInstance = null;
let lastScannedCode = "";
let lastScanAt = 0;
let isSubmittingCheckIn = false;
let notificationsPollTimer = null;
let regByEventChart = null;
let eventsByCategoryChart = null;

// Show an alert banner in a dashboard panel
function showPanelMessage(elementId, message, type) {
    const box = document.getElementById(elementId);
    if (!box) {
        return;
    }
    box.textContent = message;
    box.className = "alert alert-" + type;
}

function hidePanelMessage(elementId) {
    const box = document.getElementById(elementId);
    if (box) {
        box.className = "alert hidden";
    }
}

// Convert backend ISO timestamp to datetime-local input format (YYYY-MM-DDTHH:MM)
function toInputDateTime(isoString) {
    if (!isoString) {
        return "";
    }
    return String(isoString).slice(0, 16);
}

// Verify session and role before loading dashboard content
async function initDashboard() {
    const requiredRole = (document.body.dataset.requiredRole || "").toUpperCase();

    try {
        const response = await fetch("/api/users/me");
        if (!response.ok) {
            window.location.href = "/login.html";
            return;
        }

        currentUser = await response.json();
        const userRole = (currentUser.role || "").toUpperCase();

        if (requiredRole && userRole !== requiredRole) {
            window.location.href = getDashboardUrl(userRole);
            return;
        }

        const welcomeHeading = document.getElementById("welcomeHeading");
        const userEmailText = document.getElementById("userEmailText");
        if (welcomeHeading) {
            welcomeHeading.textContent = "Welcome, " + (currentUser.fullName || "User");
        }
        if (userEmailText) {
            userEmailText.textContent = currentUser.email || "";
        }
        const profileMeta = document.getElementById("userProfileMeta");
        if (profileMeta) {
            profileMeta.textContent = formatUserProfileSummary(currentUser);
        }

        setupNotifications();

        if (userRole === "STUDENT") {
            setupStudentTicketPanel();
            loadStudentDashboard();
        } else if (userRole === "ORGANIZER") {
            setupOrganizerForm();
            loadOrganizerDashboard();
        } else if (userRole === "ADMIN") {
            setupAdminFilters();
            setupAdminCheckIn();
            loadAdminDashboard();
        }
    } catch (error) {
        console.error("Session check failed:", error);
        window.location.href = "/login.html";
    }
}

// Cancel a registration from the student dashboard
async function cancelStudentRegistration(registrationId) {
    if (!window.confirm("Are you sure you want to cancel this registration?")) {
        return;
    }

    hidePanelMessage("studentRegMessage");
    try {
        const response = await fetch("/api/registrations/" + encodeURIComponent(registrationId), {
            method: "DELETE"
        });
        const data = await response.json();
        if (!response.ok) {
            showPanelMessage("studentRegMessage", data.message || "Unable to cancel registration.", "error");
            return;
        }

        showPanelMessage("studentRegMessage", "Registration cancelled.", "success");
        loadStudentDashboard();
        loadNotifications();
    } catch (error) {
        console.error("Cancel registration error:", error);
        showPanelMessage("studentRegMessage", "Unable to cancel registration right now.", "error");
    }
}

// Load upcoming event counts, student registrations, and upcoming cards
async function loadStudentDashboard() {
    const grid = document.getElementById("dashboardEventsGrid");
    const regBody = document.getElementById("studentRegistrationsBody");

    try {
        const [eventsResponse, regResponse] = await Promise.all([
            fetch("/api/events"),
            fetch("/api/registrations/my")
        ]);

        if (!eventsResponse.ok) {
            throw new Error("Unable to load events");
        }

        const events = await eventsResponse.json();
        const upcomingEvents = events.filter(function (event) {
            return (event.status || "").toLowerCase() === "upcoming";
        });

        document.getElementById("upcomingCount").textContent = String(upcomingEvents.length);
        document.getElementById("totalEventsCount").textContent = String(events.length);

        if (upcomingEvents.length === 0) {
            showStatusMessage(grid, "No upcoming events are listed right now.", false);
        } else {
            grid.innerHTML = "";
            upcomingEvents.slice(0, 3).forEach(function (event) {
                grid.appendChild(createEventCard(event));
            });
        }

        const registrations = regResponse.ok ? await regResponse.json() : [];
        const activeCount = registrations.filter(function (reg) {
            return (reg.status || "").toUpperCase() === "CONFIRMED";
        }).length;
        document.getElementById("myRegistrationsCount").textContent = String(activeCount);

        regBody.innerHTML = "";
        if (registrations.length === 0) {
            const row = document.createElement("tr");
            const cell = document.createElement("td");
            cell.colSpan = 7;
            cell.textContent = "You have not registered for any events yet.";
            row.appendChild(cell);
            regBody.appendChild(row);
            return;
        }

        registrations.forEach(function (reg) {
            const row = document.createElement("tr");

            const nameCell = document.createElement("td");
            const link = document.createElement("a");
            link.href = "/event-details.html?id=" + encodeURIComponent(reg.eventId);
            link.className = "text-link";
            link.textContent = reg.eventName || "Event";
            nameCell.appendChild(link);

            const dateCell = document.createElement("td");
            dateCell.textContent = formatEventDate(reg.startDateTime);

            const venueCell = document.createElement("td");
            venueCell.textContent = reg.venue || "-";

            const feeCell = document.createElement("td");
            let feeText = formatEventFee(reg.paid, reg.fee);
            if (reg.paid && reg.paymentStatus) {
                const modeNote = reg.paymentMode === "SIMULATED_LOCAL" ? "Simulated" : "Test";
                feeText += " (" + reg.paymentStatus + " - " + modeNote + ")";
            }
            feeCell.textContent = feeText;

            const statusCell = document.createElement("td");
            const statusText = (reg.status || "CONFIRMED").toUpperCase();
            const badge = document.createElement("span");
            badge.className = "status-badge " + getApprovalBadgeClass(statusText);
            badge.textContent = statusText;
            statusCell.appendChild(badge);

            const ticketCell = document.createElement("td");
            const ticketStatus = (reg.ticketStatus || "").toUpperCase();
            if (statusText === "CONFIRMED" && reg.ticketCode) {
                const ticketWrap = document.createElement("div");
                ticketWrap.className = "action-group";

                const ticketBadge = document.createElement("span");
                ticketBadge.className = "status-badge " + getApprovalBadgeClass(ticketStatus || "ISSUED");
                ticketBadge.textContent = ticketStatus || "ISSUED";

                const viewQrBtn = document.createElement("button");
                viewQrBtn.type = "button";
                viewQrBtn.className = "btn btn-secondary btn-sm";
                viewQrBtn.textContent = "View QR";
                viewQrBtn.addEventListener("click", function () {
                    openStudentQrPanel(reg);
                });

                ticketWrap.appendChild(ticketBadge);
                ticketWrap.appendChild(viewQrBtn);
                ticketCell.appendChild(ticketWrap);
            } else {
                ticketCell.textContent = "-";
            }

            const actionCell = document.createElement("td");
            const hasStarted = reg.startDateTime && new Date() >= new Date(reg.startDateTime);
            if (statusText === "CONFIRMED" && ticketStatus === "CHECKED_IN") {
                actionCell.textContent = "Checked In";
            } else if (statusText === "CONFIRMED" && !hasStarted) {
                const cancelBtn = document.createElement("button");
                cancelBtn.type = "button";
                cancelBtn.className = "btn btn-danger btn-sm";
                cancelBtn.textContent = "Cancel";
                cancelBtn.addEventListener("click", function () {
                    cancelStudentRegistration(reg.id);
                });
                actionCell.appendChild(cancelBtn);
            } else if (statusText === "PENDING_PAYMENT") {
                const group = document.createElement("div");
                group.className = "action-group";

                const payLink = document.createElement("a");
                payLink.href = "/event-details.html?id=" + encodeURIComponent(reg.eventId);
                payLink.className = "btn btn-primary btn-sm";
                payLink.textContent = "Complete Payment";

                const cancelBtn = document.createElement("button");
                cancelBtn.type = "button";
                cancelBtn.className = "btn btn-danger btn-sm";
                cancelBtn.textContent = "Cancel";
                cancelBtn.addEventListener("click", function () {
                    cancelStudentRegistration(reg.id);
                });

                group.appendChild(payLink);
                group.appendChild(cancelBtn);
                actionCell.appendChild(group);
            } else if (statusText === "CONFIRMED") {
                actionCell.textContent = "Event started";
            } else {
                actionCell.textContent = "-";
            }

            row.appendChild(nameCell);
            row.appendChild(dateCell);
            row.appendChild(venueCell);
            row.appendChild(feeCell);
            row.appendChild(statusCell);
            row.appendChild(ticketCell);
            row.appendChild(actionCell);
            regBody.appendChild(row);
        });
    } catch (error) {
        console.error("Error loading student dashboard:", error);
        showStatusMessage(grid, "Unable to load events right now.", true);
    }
}

// Wire up organizer form submit, paid toggle, cancel edit, and participants close
function setupOrganizerForm() {
    const eventForm = document.getElementById("eventForm");
    const eventPaid = document.getElementById("eventPaid");
    const eventFee = document.getElementById("eventFee");
    const cancelEditBtn = document.getElementById("cancelEditBtn");
    const organizerNameInput = document.getElementById("organizerNameInput");
    const closeParticipantsBtn = document.getElementById("closeParticipantsBtn");

    if (organizerNameInput && currentUser && !organizerNameInput.value) {
        organizerNameInput.value = currentUser.fullName || "";
    }

    if (eventPaid && eventFee) {
        eventPaid.addEventListener("change", function () {
            const isPaid = eventPaid.value === "true";
            eventFee.disabled = !isPaid;
            if (!isPaid) {
                eventFee.value = "0";
            }
        });
    }

    if (cancelEditBtn) {
        cancelEditBtn.addEventListener("click", resetOrganizerForm);
    }

    if (closeParticipantsBtn) {
        closeParticipantsBtn.addEventListener("click", function () {
            document.getElementById("participantsPanel").classList.add("hidden");
        });
    }

    if (eventForm) {
        eventForm.addEventListener("submit", handleOrganizerFormSubmit);
    }
}

function resetOrganizerForm() {
    const eventForm = document.getElementById("eventForm");
    const eventIdInput = document.getElementById("eventIdInput");
    const heading = document.getElementById("eventFormHeading");
    const saveBtn = document.getElementById("saveEventBtn");
    const cancelEditBtn = document.getElementById("cancelEditBtn");
    const eventFee = document.getElementById("eventFee");
    const organizerNameInput = document.getElementById("organizerNameInput");

    eventForm.reset();
    eventIdInput.value = "";
    heading.textContent = "Create New Event";
    saveBtn.textContent = "Submit Event";
    cancelEditBtn.classList.add("hidden");
    eventFee.value = "0";
    eventFee.disabled = true;

    if (organizerNameInput && currentUser) {
        organizerNameInput.value = currentUser.fullName || "";
    }
}

async function handleOrganizerFormSubmit(event) {
    event.preventDefault();
    hidePanelMessage("eventFormMessage");

    const editingId = document.getElementById("eventIdInput").value;
    const isPaid = document.getElementById("eventPaid").value === "true";
    const feeValue = isPaid ? Number(document.getElementById("eventFee").value) : 0;

    const payload = {
        eventName: document.getElementById("eventName").value.trim(),
        category: document.getElementById("eventCategory").value,
        venue: document.getElementById("eventVenue").value.trim(),
        organizerName: document.getElementById("organizerNameInput").value.trim(),
        startDateTime: document.getElementById("startDateTime").value,
        endDateTime: document.getElementById("endDateTime").value,
        registrationDeadline: document.getElementById("registrationDeadline").value,
        capacity: Number(document.getElementById("eventCapacity").value),
        paid: isPaid,
        fee: feeValue,
        description: document.getElementById("eventDescription").value.trim()
    };

    const saveBtn = document.getElementById("saveEventBtn");
    saveBtn.disabled = true;

    const url = editingId ? "/api/events/" + encodeURIComponent(editingId) : "/api/events";
    const method = editingId ? "PUT" : "POST";

    try {
        const response = await fetch(url, {
            method: method,
            headers: { "Content-Type": "application/json" },
            body: JSON.stringify(payload)
        });

        const data = await response.json();
        if (!response.ok) {
            showPanelMessage("eventFormMessage", data.message || "Unable to save event.", "error");
            return;
        }

        const successText = editingId
            ? "Event updated and submitted for admin review."
            : "Event created and submitted for admin approval.";
        showPanelMessage("eventFormMessage", successText, "success");
        resetOrganizerForm();
        loadOrganizerDashboard();
    } catch (error) {
        console.error("Save event error:", error);
        showPanelMessage("eventFormMessage", "Unable to save event right now.", "error");
    } finally {
        saveBtn.disabled = false;
    }
}

function startEditingEvent(item) {
    hidePanelMessage("eventFormMessage");
    document.getElementById("eventIdInput").value = item.id;
    document.getElementById("eventName").value = item.eventName || "";
    document.getElementById("eventCategory").value = item.category || "";
    document.getElementById("eventVenue").value = item.venue || "";
    document.getElementById("organizerNameInput").value = item.organizerName || "";
    document.getElementById("startDateTime").value = toInputDateTime(item.startDateTime);
    document.getElementById("endDateTime").value = toInputDateTime(item.endDateTime);
    document.getElementById("registrationDeadline").value = toInputDateTime(item.registrationDeadline);
    document.getElementById("eventCapacity").value = item.capacity || "";
    document.getElementById("eventDescription").value = item.description || "";

    const isPaid = Boolean(item.paid);
    document.getElementById("eventPaid").value = isPaid ? "true" : "false";
    const eventFee = document.getElementById("eventFee");
    eventFee.disabled = !isPaid;
    eventFee.value = isPaid ? (item.fee || 0) : "0";

    document.getElementById("eventFormHeading").textContent = "Edit Event";
    document.getElementById("saveEventBtn").textContent = "Update Event";
    document.getElementById("cancelEditBtn").classList.remove("hidden");
    window.scrollTo({ top: 0, behavior: "smooth" });
}

async function deleteManagedEvent(eventId, reloadFn, messageElementId) {
    if (!window.confirm("Are you sure you want to delete this event?")) {
        return;
    }

    try {
        const response = await fetch("/api/events/" + encodeURIComponent(eventId), {
            method: "DELETE"
        });
        const data = await response.json();
        if (!response.ok) {
            showPanelMessage(messageElementId, data.message || "Unable to delete event.", "error");
            return;
        }

        showPanelMessage(messageElementId, "Event deleted successfully.", "success");
        reloadFn();
    } catch (error) {
        console.error("Delete event error:", error);
        showPanelMessage(messageElementId, "Unable to delete event right now.", "error");
    }
}

// Load registered participants for one organizer event
async function loadEventParticipants(eventId, eventName) {
    const panel = document.getElementById("participantsPanel");
    const title = document.getElementById("participantsTitle");
    const tbody = document.getElementById("participantsBody");

    hidePanelMessage("participantsMessage");
    title.textContent = "Participants: " + (eventName || "Event");
    panel.classList.remove("hidden");
    tbody.innerHTML = "";

    const loadingRow = document.createElement("tr");
    const loadingCell = document.createElement("td");
    loadingCell.colSpan = 5;
    loadingCell.textContent = "Loading participants...";
    loadingRow.appendChild(loadingCell);
    tbody.appendChild(loadingRow);

    try {
        const response = await fetch("/api/events/" + encodeURIComponent(eventId) + "/registrations");
        const data = await response.json();
        if (!response.ok) {
            showPanelMessage("participantsMessage", data.message || "Unable to load participants.", "error");
            tbody.innerHTML = "";
            return;
        }

        tbody.innerHTML = "";
        if (data.length === 0) {
            const row = document.createElement("tr");
            const cell = document.createElement("td");
            cell.colSpan = 5;
            cell.textContent = "No students have registered for this event yet.";
            row.appendChild(cell);
            tbody.appendChild(row);
            return;
        }

        data.forEach(function (item) {
            const row = document.createElement("tr");

            const nameCell = document.createElement("td");
            nameCell.textContent = item.studentName || "-";

            const academicCell = document.createElement("td");
            academicCell.textContent = formatStudentAcademicSummary(item);

            const emailCell = document.createElement("td");
            emailCell.textContent = item.studentEmail || "-";

            const statusCell = document.createElement("td");
            const statusText = (item.status || "CONFIRMED").toUpperCase();
            const badge = document.createElement("span");
            badge.className = "status-badge " + getApprovalBadgeClass(statusText);
            badge.textContent = statusText;
            statusCell.appendChild(badge);

            const dateCell = document.createElement("td");
            dateCell.textContent = formatEventDate(item.registrationDate);

            row.appendChild(nameCell);
            row.appendChild(academicCell);
            row.appendChild(emailCell);
            row.appendChild(statusCell);
            row.appendChild(dateCell);
            tbody.appendChild(row);
        });
    } catch (error) {
        console.error("Load participants error:", error);
        showPanelMessage("participantsMessage", "Unable to load participants right now.", "error");
        tbody.innerHTML = "";
    }
}

// Load organizer's own events and update summary cards
async function loadOrganizerDashboard() {
    const tbody = document.getElementById("organizerEventsBody");
    try {
        const response = await fetch("/api/events/my");
        if (!response.ok) {
            throw new Error("Unable to load your events");
        }

        organizerEvents = await response.json();
        const approvedCount = organizerEvents.filter(function (e) {
            return (e.approvalStatus || "").toUpperCase() === "APPROVED";
        }).length;
        const pendingCount = organizerEvents.filter(function (e) {
            return (e.approvalStatus || "").toUpperCase() === "PENDING";
        }).length;

        document.getElementById("myEventsCount").textContent = String(organizerEvents.length);
        document.getElementById("approvedEventsCount").textContent = String(approvedCount);
        document.getElementById("pendingEventsCount").textContent = String(pendingCount);

        tbody.innerHTML = "";
        if (organizerEvents.length === 0) {
            const row = document.createElement("tr");
            const cell = document.createElement("td");
            cell.colSpan = 7;
            cell.textContent = "You have not created any events yet. Use the form above to add one.";
            row.appendChild(cell);
            tbody.appendChild(row);
            return;
        }

        organizerEvents.forEach(function (item) {
            const row = document.createElement("tr");

            const nameCell = document.createElement("td");
            const link = document.createElement("a");
            link.href = "/event-details.html?id=" + encodeURIComponent(item.id);
            link.className = "text-link";
            link.textContent = item.eventName || "Untitled";
            nameCell.appendChild(link);

            const categoryCell = document.createElement("td");
            categoryCell.textContent = item.category || "-";

            const dateCell = document.createElement("td");
            dateCell.textContent = formatEventDate(item.startDateTime);

            const capacityCell = document.createElement("td");
            const booked = item.registeredCount !== null && item.registeredCount !== undefined ? item.registeredCount : 0;
            capacityCell.textContent = item.capacity ? booked + " / " + item.capacity : "-";

            const feeCell = document.createElement("td");
            feeCell.textContent = formatEventFee(item.paid, item.fee);

            const approvalCell = document.createElement("td");
            const badge = document.createElement("span");
            const approvalText = (item.approvalStatus || "PENDING").toUpperCase();
            badge.className = "status-badge " + getApprovalBadgeClass(approvalText);
            badge.textContent = approvalText;
            approvalCell.appendChild(badge);

            const actionsCell = document.createElement("td");
            const actions = document.createElement("div");
            actions.className = "action-group";

            const participantsBtn = document.createElement("button");
            participantsBtn.type = "button";
            participantsBtn.className = "btn btn-secondary btn-sm";
            participantsBtn.textContent = "Participants";
            participantsBtn.addEventListener("click", function () {
                loadEventParticipants(item.id, item.eventName);
            });

            const editBtn = document.createElement("button");
            editBtn.type = "button";
            editBtn.className = "btn btn-secondary btn-sm";
            editBtn.textContent = "Edit";
            editBtn.addEventListener("click", function () {
                startEditingEvent(item);
            });

            const deleteBtn = document.createElement("button");
            deleteBtn.type = "button";
            deleteBtn.className = "btn btn-danger btn-sm";
            deleteBtn.textContent = "Delete";
            deleteBtn.addEventListener("click", function () {
                deleteManagedEvent(item.id, loadOrganizerDashboard, "organizerTableMessage");
            });

            actions.appendChild(participantsBtn);
            actions.appendChild(editBtn);
            actions.appendChild(deleteBtn);
            actionsCell.appendChild(actions);

            row.appendChild(nameCell);
            row.appendChild(categoryCell);
            row.appendChild(dateCell);
            row.appendChild(capacityCell);
            row.appendChild(feeCell);
            row.appendChild(approvalCell);
            row.appendChild(actionsCell);
            tbody.appendChild(row);
        });
    } catch (error) {
        console.error("Error loading organizer dashboard:", error);
        showPanelMessage("organizerTableMessage", "Unable to load your events right now.", "error");
        tbody.innerHTML = "";
    }
}

// Setup admin approval filter tabs
function setupAdminFilters() {
    const tabs = document.querySelectorAll(".filter-tab[data-approval]");
    tabs.forEach(function (tab) {
        tab.addEventListener("click", function () {
            tabs.forEach(function (item) {
                item.classList.remove("active");
            });
            tab.classList.add("active");
            selectedApprovalFilter = tab.dataset.approval || "all";
            renderAdminEvents();
        });
    });
}

async function updateEventApproval(eventId, newStatus) {
    hidePanelMessage("adminEventMessage");
    try {
        const response = await fetch("/api/events/" + encodeURIComponent(eventId) + "/status", {
            method: "PATCH",
            headers: { "Content-Type": "application/json" },
            body: JSON.stringify({ approvalStatus: newStatus })
        });
        const data = await response.json();
        if (!response.ok) {
            showPanelMessage("adminEventMessage", data.message || "Unable to update status.", "error");
            return;
        }

        showPanelMessage("adminEventMessage", "Event marked as " + newStatus + ".", "success");
        loadAdminDashboard();
    } catch (error) {
        console.error("Approval update error:", error);
        showPanelMessage("adminEventMessage", "Unable to update event status right now.", "error");
    }
}

function renderAdminEvents() {
    const tbody = document.getElementById("adminEventsBody");
    const filtered = adminEvents.filter(function (item) {
        if (selectedApprovalFilter === "all") {
            return true;
        }
        return (item.approvalStatus || "PENDING").toUpperCase() === selectedApprovalFilter;
    });

    tbody.innerHTML = "";
    if (filtered.length === 0) {
        const row = document.createElement("tr");
        const cell = document.createElement("td");
        cell.colSpan = 7;
        cell.textContent = "No events found in this status.";
        row.appendChild(cell);
        tbody.appendChild(row);
        return;
    }

    filtered.forEach(function (item) {
        const row = document.createElement("tr");

        const nameCell = document.createElement("td");
        const link = document.createElement("a");
        link.href = "/event-details.html?id=" + encodeURIComponent(item.id);
        link.className = "text-link";
        link.textContent = item.eventName || "Untitled";
        nameCell.appendChild(link);

        const organizerCell = document.createElement("td");
        organizerCell.textContent = item.organizerName || "-";

        const categoryCell = document.createElement("td");
        categoryCell.textContent = item.category || "-";

        const dateCell = document.createElement("td");
        dateCell.textContent = formatEventDate(item.startDateTime);

        const feeCell = document.createElement("td");
        feeCell.textContent = formatEventFee(item.paid, item.fee);

        const approvalCell = document.createElement("td");
        const badge = document.createElement("span");
        const statusText = (item.approvalStatus || "PENDING").toUpperCase();
        badge.className = "status-badge " + getApprovalBadgeClass(statusText);
        badge.textContent = statusText;
        approvalCell.appendChild(badge);

        const actionsCell = document.createElement("td");
        const actions = document.createElement("div");
        actions.className = "action-group";

        if (statusText !== "APPROVED") {
            const approveBtn = document.createElement("button");
            approveBtn.type = "button";
            approveBtn.className = "btn btn-success btn-sm";
            approveBtn.textContent = "Approve";
            approveBtn.addEventListener("click", function () {
                updateEventApproval(item.id, "APPROVED");
            });
            actions.appendChild(approveBtn);
        }

        if (statusText !== "REJECTED") {
            const rejectBtn = document.createElement("button");
            rejectBtn.type = "button";
            rejectBtn.className = "btn btn-secondary btn-sm";
            rejectBtn.textContent = "Reject";
            rejectBtn.addEventListener("click", function () {
                updateEventApproval(item.id, "REJECTED");
            });
            actions.appendChild(rejectBtn);
        }

        const deleteBtn = document.createElement("button");
        deleteBtn.type = "button";
        deleteBtn.className = "btn btn-danger btn-sm";
        deleteBtn.textContent = "Delete";
        deleteBtn.addEventListener("click", function () {
            deleteManagedEvent(item.id, loadAdminDashboard, "adminEventMessage");
        });
        actions.appendChild(deleteBtn);

        actionsCell.appendChild(actions);

        row.appendChild(nameCell);
        row.appendChild(organizerCell);
        row.appendChild(categoryCell);
        row.appendChild(dateCell);
        row.appendChild(feeCell);
        row.appendChild(approvalCell);
        row.appendChild(actionsCell);
        tbody.appendChild(row);
    });
}

// Load overview counts, events queue, and users table for admin dashboard
async function loadAdminDashboard() {
    const usersBody = document.getElementById("adminUsersBody");
    const adminError = document.getElementById("adminError");

    try {
        const [overviewResponse, eventsResponse, analyticsResponse] = await Promise.all([
            fetch("/api/admin/overview"),
            fetch("/api/admin/events"),
            fetch("/api/admin/analytics")
        ]);

        if (!overviewResponse.ok) {
            const errorData = await overviewResponse.json().catch(function () {
                return {};
            });
            throw new Error(errorData.message || "Unable to load admin overview.");
        }

        const data = await overviewResponse.json();
        document.getElementById("studentCount").textContent = String(data.studentCount ?? 0);
        document.getElementById("organizerCount").textContent = String(data.organizerCount ?? 0);
        document.getElementById("totalEventsCount").textContent = String(data.totalEvents ?? 0);
        document.getElementById("pendingApprovalCount").textContent = String(data.pendingApprovalCount ?? 0);
        const confirmedEl = document.getElementById("confirmedRegistrationsCount");
        if (confirmedEl) {
            confirmedEl.textContent = String(data.confirmedRegistrationCount ?? 0);
        }

        if (analyticsResponse.ok) {
            const analyticsData = await analyticsResponse.json();
            renderAdminAnalyticsCharts(analyticsData);
        }

        if (eventsResponse.ok) {
            adminEvents = await eventsResponse.json();
            renderAdminEvents();
            populateCheckInEvents();
        }

        const users = Array.isArray(data.users) ? data.users : [];
        usersBody.innerHTML = "";

        if (users.length === 0) {
            const row = document.createElement("tr");
            const cell = document.createElement("td");
            cell.colSpan = 6;
            cell.textContent = "No users registered yet.";
            row.appendChild(cell);
            usersBody.appendChild(row);
            return;
        }

        users.forEach(function (user) {
            const row = document.createElement("tr");

            const idCell = document.createElement("td");
            idCell.textContent = String(user.id || "");

            const nameCell = document.createElement("td");
            nameCell.textContent = user.fullName || "-";

            const emailCell = document.createElement("td");
            emailCell.textContent = user.email || "-";

            const roleCell = document.createElement("td");
            roleCell.textContent = user.role || "-";

            const detailsCell = document.createElement("td");
            detailsCell.textContent = formatUserProfileSummary(user) || "-";

            const dateCell = document.createElement("td");
            dateCell.textContent = formatEventDate(user.createdAt);

            row.appendChild(idCell);
            row.appendChild(nameCell);
            row.appendChild(emailCell);
            row.appendChild(roleCell);
            row.appendChild(detailsCell);
            row.appendChild(dateCell);
            usersBody.appendChild(row);
        });
    } catch (error) {
        console.error("Error loading admin overview:", error);
        if (adminError) {
            adminError.textContent = error.message;
            adminError.classList.remove("hidden");
        }
        usersBody.innerHTML = "";
    }
}

// Student QR ticket preview panel helpers
function setupStudentTicketPanel() {
    const closeBtn = document.getElementById("closeTicketQrBtn");
    if (closeBtn) {
        closeBtn.addEventListener("click", function () {
            document.getElementById("ticketQrPanel").classList.add("hidden");
        });
    }
}

function openStudentQrPanel(reg) {
    const panel = document.getElementById("ticketQrPanel");
    if (!panel) {
        return;
    }
    const qrUrl = reg.qrImageUrl || ("/api/tickets/" + encodeURIComponent(reg.id) + "/qr");
    document.getElementById("ticketQrTitle").textContent = "QR Ticket: " + (reg.eventName || "Event");
    document.getElementById("ticketQrImage").src = qrUrl + "?t=" + Date.now();
    document.getElementById("ticketCodeValue").textContent = reg.ticketCode || "-";
    document.getElementById("ticketStatusValue").textContent = reg.ticketStatus || "ISSUED";
    document.getElementById("ticketEventDateValue").textContent = formatEventDate(reg.startDateTime);
    document.getElementById("ticketEventVenueValue").textContent = reg.venue || "-";

    const dlLink = document.getElementById("downloadQrLink");
    dlLink.href = qrUrl;
    dlLink.download = "eventhive-ticket-" + (reg.ticketCode || reg.id) + ".png";

    panel.classList.remove("hidden");
    panel.scrollIntoView({ behavior: "smooth", block: "nearest" });
}

// Admin QR scanner and manual check-in helpers
function setupAdminCheckIn() {
    const eventSelect = document.getElementById("checkInEventSelect");
    const manualForm = document.getElementById("manualCheckInForm");
    const toggleScannerBtn = document.getElementById("toggleQrScannerBtn");

    if (eventSelect) {
        eventSelect.addEventListener("change", loadCheckInEventSummary);
    }

    if (manualForm) {
        manualForm.addEventListener("submit", function (event) {
            event.preventDefault();
            const codeInput = document.getElementById("manualTicketCodeInput");
            submitCheckIn(codeInput.value);
        });
    }

    if (toggleScannerBtn) {
        toggleScannerBtn.addEventListener("click", toggleAdminQrScanner);
    }
}

function populateCheckInEvents() {
    const eventSelect = document.getElementById("checkInEventSelect");
    if (!eventSelect) {
        return;
    }

    const previousValue = eventSelect.value;
    eventSelect.innerHTML = "";

    const anyOption = document.createElement("option");
    anyOption.value = "";
    anyOption.textContent = "Any Approved Event";
    eventSelect.appendChild(anyOption);

    adminEvents.filter(function (item) {
        return (item.approvalStatus || "").toUpperCase() === "APPROVED";
    }).forEach(function (item) {
        const option = document.createElement("option");
        option.value = String(item.id);
        option.textContent = item.eventName || ("Event #" + item.id);
        eventSelect.appendChild(option);
    });

    eventSelect.value = previousValue;
    loadCheckInEventSummary();
}

async function loadCheckInEventSummary() {
    const eventSelect = document.getElementById("checkInEventSelect");
    const summaryText = document.getElementById("checkInAttendanceSummary");
    if (!eventSelect || !summaryText) {
        return;
    }

    const selectedEventId = eventSelect.value;
    if (!selectedEventId) {
        summaryText.textContent = "Select an event to enforce gate matching and view live attendance.";
        return;
    }

    try {
        const res = await fetch("/api/tickets/event-summary/" + encodeURIComponent(selectedEventId));
        if (!res.ok) {
            summaryText.textContent = "Unable to load event attendance.";
            return;
        }
        const data = await res.json();
        summaryText.textContent = "Checked In: " + (data.checkedInCount ?? 0) + " / " + (data.confirmedCount ?? 0) + " confirmed";
    } catch (error) {
        summaryText.textContent = "Unable to load event attendance.";
    }
}

function toggleAdminQrScanner() {
    const readerBox = document.getElementById("qrScannerReader");
    const toggleBtn = document.getElementById("toggleQrScannerBtn");
    if (!readerBox || !toggleBtn) {
        return;
    }

    if (qrScannerInstance) {
        qrScannerInstance.clear().catch(function () {});
        qrScannerInstance = null;
        readerBox.classList.add("hidden");
        readerBox.innerHTML = "";
        toggleBtn.textContent = "Start QR Scanner";
        return;
    }

    if (typeof window.Html5QrcodeScanner !== "function") {
        renderCheckInResult({
            resultStatus: "INVALID",
            message: "QR scanner library could not load. Use Manual Ticket Code Entry."
        });
        return;
    }

    readerBox.classList.remove("hidden");
    toggleBtn.textContent = "Stop QR Scanner";

    const config = {
        fps: 10,
        qrbox: { width: 220, height: 220 },
        rememberLastUsedCamera: true
    };
    if (typeof window.Html5QrcodeScanType !== "undefined") {
        config.supportedScanTypes = [
            window.Html5QrcodeScanType.SCAN_TYPE_CAMERA,
            window.Html5QrcodeScanType.SCAN_TYPE_FILE
        ];
    }

    qrScannerInstance = new window.Html5QrcodeScanner("qrScannerReader", config, false);
    qrScannerInstance.render(function (decodedText) {
        const cleaned = String(decodedText || "").trim();
        const now = Date.now();
        if (!cleaned || isSubmittingCheckIn) {
            return;
        }
        if (cleaned === lastScannedCode && (now - lastScanAt) < 3000) {
            return;
        }
        lastScannedCode = cleaned;
        lastScanAt = now;
        const input = document.getElementById("manualTicketCodeInput");
        if (input) {
            input.value = cleaned;
        }
        submitCheckIn(cleaned);
    });
}

async function submitCheckIn(ticketCode) {
    const eventSelect = document.getElementById("checkInEventSelect");
    const manualBtn = document.getElementById("manualCheckInBtn");
    const cleaned = String(ticketCode || "").trim();
    if (!cleaned || isSubmittingCheckIn) {
        return;
    }

    isSubmittingCheckIn = true;
    if (manualBtn) {
        manualBtn.disabled = true;
    }

    try {
        const payload = { ticketCode: cleaned };
        if (eventSelect && eventSelect.value) {
            payload.eventId = Number(eventSelect.value);
        }

        const res = await fetch("/api/tickets/check-in", {
            method: "POST",
            headers: { "Content-Type": "application/json" },
            body: JSON.stringify(payload)
        });
        const data = await res.json();
        renderCheckInResult(data);
        loadCheckInEventSummary();
        if (data.resultStatus === "VALID") {
            loadAdminDashboard();
        }
    } catch (error) {
        renderCheckInResult({
            resultStatus: "INVALID",
            message: "Unable to reach the server for check-in validation."
        });
    } finally {
        isSubmittingCheckIn = false;
        if (manualBtn) {
            manualBtn.disabled = false;
        }
    }
}

function renderCheckInResult(data) {
    const box = document.getElementById("checkInResultBox");
    if (!box) {
        return;
    }

    const status = (data.resultStatus || "INVALID").toUpperCase();
    let cssClass = "checkin-result checkin-result-error";
    let headingText = "Invalid Ticket";

    if (status === "VALID") {
        cssClass = "checkin-result checkin-result-valid";
        headingText = "Valid Ticket - Checked In";
    } else if (status === "ALREADY_CHECKED_IN") {
        cssClass = "checkin-result checkin-result-warning";
        headingText = "Already Checked In";
    } else if (status === "WRONG_EVENT") {
        cssClass = "checkin-result checkin-result-error";
        headingText = "Wrong Event";
    }

    box.className = cssClass;
    box.innerHTML = "";

    const heading = document.createElement("h4");
    heading.textContent = headingText;
    box.appendChild(heading);

    const msgPara = document.createElement("p");
    msgPara.textContent = data.message || "";
    box.appendChild(msgPara);

    if (data.studentName) {
        const studentPara = document.createElement("p");
        studentPara.textContent = "Student: " + data.studentName + (data.studentEmail ? " (" + data.studentEmail + ")" : "");
        box.appendChild(studentPara);
    }

    if (data.eventName) {
        const eventPara = document.createElement("p");
        eventPara.textContent = "Event: " + data.eventName;
        box.appendChild(eventPara);
    }

    if (data.ticketCode) {
        const codePara = document.createElement("p");
        codePara.textContent = "Ticket Code: " + data.ticketCode;
        box.appendChild(codePara);
    }
}

// In-app notifications panel setup and 30-second polling
function setupNotifications() {
    const markAllBtn = document.getElementById("markAllReadBtn");
    if (markAllBtn) {
        markAllBtn.addEventListener("click", markAllNotificationsRead);
    }

    loadNotifications();
    if (!notificationsPollTimer) {
        notificationsPollTimer = window.setInterval(loadNotifications, 30000);
    }
}

async function loadNotifications() {
    const listEl = document.getElementById("notificationsList");
    const badgeEl = document.getElementById("unreadNotifBadge");
    if (!listEl || !badgeEl) {
        return;
    }

    try {
        const res = await fetch("/api/notifications/my");
        if (!res.ok) {
            return;
        }
        const data = await res.json();
        const unreadCount = data.unreadCount ?? 0;
        const items = Array.isArray(data.notifications) ? data.notifications : [];

        badgeEl.textContent = String(unreadCount);
        listEl.innerHTML = "";

        if (items.length === 0) {
            const emptyLi = document.createElement("li");
            emptyLi.className = "notif-empty";
            emptyLi.textContent = "No in-app notifications yet.";
            listEl.appendChild(emptyLi);
            return;
        }

        items.forEach(function (item) {
            const li = document.createElement("li");
            li.className = item.read ? "notif-item" : "notif-item notif-item-unread";

            const contentDiv = document.createElement("div");
            contentDiv.className = "notif-content";

            const metaDiv = document.createElement("div");
            metaDiv.className = "notif-meta";

            const typeSpan = document.createElement("span");
            typeSpan.className = item.read ? "status-badge badge-info" : "status-badge badge-approved";
            typeSpan.textContent = item.type || "INFO";

            const timeSpan = document.createElement("span");
            timeSpan.textContent = formatNotifTime(item.createdAt);

            metaDiv.appendChild(typeSpan);
            metaDiv.appendChild(timeSpan);

            const msgPara = document.createElement("p");
            msgPara.className = "notif-message";
            msgPara.textContent = item.message || "";

            contentDiv.appendChild(metaDiv);
            contentDiv.appendChild(msgPara);
            li.appendChild(contentDiv);

            if (!item.read) {
                const readBtn = document.createElement("button");
                readBtn.type = "button";
                readBtn.className = "btn btn-secondary btn-sm";
                readBtn.textContent = "Mark Read";
                readBtn.addEventListener("click", function () {
                    markSingleNotificationRead(item.id);
                });
                li.appendChild(readBtn);
            } else {
                const doneSpan = document.createElement("span");
                doneSpan.className = "notif-empty";
                doneSpan.textContent = "Read";
                li.appendChild(doneSpan);
            }

            listEl.appendChild(li);
        });
    } catch (error) {
        // Keep silent between polling cycles
    }
}

async function markSingleNotificationRead(notificationId) {
    hidePanelMessage("notificationsMessage");
    try {
        const res = await fetch("/api/notifications/" + encodeURIComponent(notificationId) + "/read", {
            method: "PATCH"
        });
        const data = await res.json();
        if (!res.ok) {
            showPanelMessage("notificationsMessage", data.message || "Unable to update notification.", "error");
            return;
        }
        loadNotifications();
    } catch (error) {
        showPanelMessage("notificationsMessage", "Unable to update notification right now.", "error");
    }
}

async function markAllNotificationsRead() {
    hidePanelMessage("notificationsMessage");
    try {
        const res = await fetch("/api/notifications/read-all", {
            method: "PATCH"
        });
        const data = await res.json();
        if (!res.ok) {
            showPanelMessage("notificationsMessage", data.message || "Unable to mark notifications read.", "error");
            return;
        }
        loadNotifications();
    } catch (error) {
        showPanelMessage("notificationsMessage", "Unable to mark notifications read right now.", "error");
    }
}

function formatNotifTime(isoString) {
    if (!isoString) {
        return "";
    }
    const d = new Date(isoString);
    if (isNaN(d.getTime())) {
        return "";
    }
    return d.toLocaleString("en-IN", {
        day: "numeric",
        month: "short",
        hour: "2-digit",
        minute: "2-digit"
    });
}

// Render Chart.js analytics from real MySQL counts (destroying old instances first)
function renderAdminAnalyticsCharts(analytics) {
    const summaryEl = document.getElementById("analyticsSummaryNote");
    if (summaryEl) {
        summaryEl.textContent = "Live MySQL Totals: "
            + (analytics.confirmedRegistrationCount ?? 0) + " confirmed registrations | "
            + (analytics.checkedInCount ?? 0) + " tickets checked in.";
    }

    if (typeof window.Chart !== "function") {
        if (summaryEl) {
            summaryEl.textContent += " (Chart library unavailable.)";
        }
        return;
    }

    const regCanvas = document.getElementById("registrationsByEventChart");
    const catCanvas = document.getElementById("eventsByCategoryChart");
    if (!regCanvas || !catCanvas) {
        return;
    }

    if (regByEventChart) {
        regByEventChart.destroy();
        regByEventChart = null;
    }
    if (eventsByCategoryChart) {
        eventsByCategoryChart.destroy();
        eventsByCategoryChart = null;
    }

    const regRows = Array.isArray(analytics.registrationsByEvent) ? analytics.registrationsByEvent.slice(0, 8) : [];
    const regLabels = regRows.map(function (item) {
        return item.eventName || "Event";
    });
    const regValues = regRows.map(function (item) {
        return item.confirmedCount ?? 0;
    });

    regByEventChart = new window.Chart(regCanvas, {
        type: "bar",
        data: {
            labels: regLabels,
            datasets: [{
                label: "Confirmed Registrations",
                data: regValues,
                backgroundColor: "#243B64",
                borderRadius: 4
            }]
        },
        options: {
            responsive: true,
            maintainAspectRatio: false,
            scales: {
                y: {
                    beginAtZero: true,
                    ticks: {
                        precision: 0
                    }
                }
            },
            plugins: {
                legend: {
                    display: false
                }
            }
        }
    });

    const catRows = Array.isArray(analytics.eventsByCategory) ? analytics.eventsByCategory : [];
    const catLabels = catRows.map(function (item) {
        return item.category || "General";
    });
    const catValues = catRows.map(function (item) {
        return item.count ?? 0;
    });

    eventsByCategoryChart = new window.Chart(catCanvas, {
        type: "doughnut",
        data: {
            labels: catLabels,
            datasets: [{
                data: catValues,
                backgroundColor: [
                    "#243B64",
                    "#3B82A0",
                    "#23845B",
                    "#B7791F",
                    "#5C7AEA",
                    "#8B5CF6"
                ]
            }]
        },
        options: {
            responsive: true,
            maintainAspectRatio: false,
            plugins: {
                legend: {
                    position: "bottom"
                }
            }
        }
    });
}

// Format student academic info or club 6-digit ID safely
function formatStudentAcademicSummary(item) {
    const parts = [];
    if (item.rollNo) {
        parts.push("Roll: " + item.rollNo);
    }
    if (item.course) {
        parts.push(item.course);
    }
    if (item.batch) {
        parts.push("Batch " + item.batch);
    }
    return parts.length > 0 ? parts.join(" | ") : "-";
}

function formatUserProfileSummary(user) {
    const role = (user.role || "").toUpperCase();
    if (role === "STUDENT") {
        return formatStudentAcademicSummary(user);
    }
    if (role === "ORGANIZER" && user.clubId) {
        return "Club ID: " + user.clubId;
    }
    return "";
}

initDashboard();
