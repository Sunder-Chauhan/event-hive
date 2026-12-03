
const params = new URLSearchParams(window.location.search);
const eventId = params.get("id");

const detailContainer = document.getElementById("event-detail-content");

async function loadEventDetails() {

    if (!eventId) {
        detailContainer.innerHTML = "<h2>Event ID not found.</h2>";
        return;
    }

    try {
        const response = await fetch(`/api/events/${eventId}`);

        if (!response.ok) {
            throw new Error("Event not found");
        }

        const event = await response.json();

        const startDate = new Date(event.startDateTime);
        const endDate = new Date(event.endDateTime);

        const formatDate = date =>
            date.toLocaleDateString("en-IN", {
                day: "numeric",
                month: "long",
                year: "numeric"
            });

        const formatTime = date =>
            date.toLocaleTimeString("en-IN", {
                hour: "2-digit",
                minute: "2-digit"
            });

        detailContainer.innerHTML = `
            <div class="event-detail-card">

                <div class="event-detail-heading">
                    <span class="event-category">
                        ${event.category}
                    </span>

                    <h1>${event.eventName}</h1>

                    <span class="event-status">
                        ${event.status}
                    </span>
                </div>

                <div class="event-detail-info">

                    <div class="detail-item">
                        <strong>About the Event</strong>
                        <p>${event.description}</p>
                    </div>

                    <div class="detail-item">
                        <strong>Date</strong>
                        <p>${formatDate(startDate)}</p>
                    </div>

                    <div class="detail-item">
                        <strong>Time</strong>
                        <p>${formatTime(startDate)} - ${formatTime(endDate)}</p>
                    </div>

                    <div class="detail-item">
                        <strong>Venue</strong>
                        <p>${event.venue}</p>
                    </div>

                    <div class="detail-item">
                        <strong>Organized By</strong>
                        <p>${event.organizerName}</p>
                    </div>

                </div>

                <a href="events.html" class="event-link">
                    ← Back to Explore Events
                </a>

            </div>
        `;

    } catch (error) {
        detailContainer.innerHTML = `
            <h2>Unable to load event details.</h2>
            <p>Please try again later.</p>
        `;
        console.error(error);
    }
}

loadEventDetails();
