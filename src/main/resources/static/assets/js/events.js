const eventTabs = document.querySelectorAll(".event-tab");
const eventGrid = document.getElementById("eventGrid");
const searchInput = document.getElementById("searchInput");
const categoryFilter = document.getElementById("categoryFilter");

let allEvents = [];
let selectedStatus = "all";

// Get events from the backend
async function loadEvents() {
    try {
        const response = await fetch("/api/events");

        if (!response.ok) {
            throw new Error("Unable to fetch events");
        }

        const events = await response.json();
        allEvents = Array.isArray(events) ? events : [];

        populateCategoryOptions(allEvents);
        applyFilters();
    } catch (error) {
        console.error("Error loading events:", error);
        showStatusMessage(eventGrid, "Unable to load events. Please try again later.", true);
    }
}

// Fill the category dropdown from loaded events
function populateCategoryOptions(events) {
    if (!categoryFilter) {
        return;
    }

    const categories = [];
    events.forEach(function (event) {
        const category = (event.category || "").trim();
        if (category && !categories.includes(category)) {
            categories.push(category);
        }
    });

    categories.sort();

    categories.forEach(function (category) {
        const option = document.createElement("option");
        option.value = category.toLowerCase();
        option.textContent = category;
        categoryFilter.appendChild(option);
    });
}

// Filter events by search text, category, and status tab
function applyFilters() {
    if (allEvents.length === 0) {
        showStatusMessage(eventGrid, "No events are available right now.", false);
        return;
    }

    const searchText = searchInput ? searchInput.value.trim().toLowerCase() : "";
    const selectedCategory = categoryFilter ? categoryFilter.value.toLowerCase() : "all";

    const filteredEvents = allEvents.filter(function (event) {
        const status = (event.status || "").toLowerCase();
        const category = (event.category || "").toLowerCase();
        const searchableText = [
            event.eventName || "",
            event.description || "",
            event.venue || "",
            event.organizerName || "",
            event.category || ""
        ].join(" ").toLowerCase();

        const matchesStatus = selectedStatus === "all" || status === selectedStatus;
        const matchesCategory = selectedCategory === "all" || category === selectedCategory;
        const matchesSearch = !searchText || searchableText.includes(searchText);

        return matchesStatus && matchesCategory && matchesSearch;
    });

    if (filteredEvents.length === 0) {
        showStatusMessage(eventGrid, "No matching events found.", false);
        return;
    }

    eventGrid.innerHTML = "";
    filteredEvents.forEach(function (event) {
        eventGrid.appendChild(createEventCard(event));
    });
}

// Handle status tab clicks
eventTabs.forEach(function (tab) {
    tab.addEventListener("click", function () {
        eventTabs.forEach(function (item) {
            item.classList.remove("active");
        });

        tab.classList.add("active");
        selectedStatus = tab.dataset.status || tab.textContent.trim().toLowerCase();
        applyFilters();
    });
});

if (searchInput) {
    searchInput.addEventListener("input", applyFilters);
}

if (categoryFilter) {
    categoryFilter.addEventListener("change", applyFilters);
}

loadEvents();
