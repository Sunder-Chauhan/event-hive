const galleryGrid = document.getElementById("publicGalleryGrid");
const gallerySearchInput = document.getElementById("gallerySearchInput");
const galleryEventFilter = document.getElementById("galleryEventFilter");
const galleryCountLine = document.getElementById("galleryCountLine");
const galleryTypeTabs = document.querySelectorAll(".event-tab[data-media-type]");

let allPublicGalleryItems = [];
let selectedGalleryType = "all";

function applyGalleryFilters() {
    const query = (gallerySearchInput ? gallerySearchInput.value : "").trim().toLowerCase();
    const selectedEventId = galleryEventFilter ? galleryEventFilter.value : "all";

    const filtered = allPublicGalleryItems.filter(function (item) {
        const matchesType = selectedGalleryType === "all"
            || (item.mediaType || "").toUpperCase() === selectedGalleryType.toUpperCase();
        const matchesEvent = selectedEventId === "all"
            || String(item.eventId) === String(selectedEventId);
        const matchesSearch = !query
            || (item.caption || "").toLowerCase().includes(query)
            || (item.eventName || "").toLowerCase().includes(query)
            || (item.eventCategory || "").toLowerCase().includes(query)
            || (item.uploadedByName || "").toLowerCase().includes(query);
        return matchesType && matchesEvent && matchesSearch;
    });

    if (galleryCountLine) {
        const photoCount = filtered.filter(function (item) {
            return (item.mediaType || "").toUpperCase() === "PHOTO";
        }).length;
        const videoCount = filtered.filter(function (item) {
            return (item.mediaType || "").toUpperCase() === "VIDEO";
        }).length;
        galleryCountLine.textContent = "Showing " + filtered.length + " item(s) (" + photoCount + " photo(s), " + videoCount + " video(s))";
    }

    if (filtered.length === 0) {
        showStatusMessage(galleryGrid, "No photos or videos match this filter yet.", false);
        return;
    }

    galleryGrid.innerHTML = "";
    filtered.forEach(function (item, index) {
        galleryGrid.appendChild(createGalleryCard(item, index, filtered, {}));
    });
}

function populateGalleryEventDropdown(events, items, preselectedEventId) {
    if (!galleryEventFilter) {
        return;
    }

    const eventMap = new Map();
    events.forEach(function (event) {
        eventMap.set(String(event.id), event.eventName || ("Event #" + event.id));
    });
    items.forEach(function (item) {
        if (item.eventId && !eventMap.has(String(item.eventId))) {
            eventMap.set(String(item.eventId), item.eventName || ("Event #" + item.eventId));
        }
    });

    galleryEventFilter.innerHTML = "";
    const allOption = document.createElement("option");
    allOption.value = "all";
    allOption.textContent = "All Events";
    galleryEventFilter.appendChild(allOption);

    Array.from(eventMap.entries()).forEach(function (entry) {
        const option = document.createElement("option");
        option.value = entry[0];
        option.textContent = entry[1];
        galleryEventFilter.appendChild(option);
    });

    if (preselectedEventId && eventMap.has(String(preselectedEventId))) {
        galleryEventFilter.value = String(preselectedEventId);
    }
}

async function initPublicGallery() {
    const params = new URLSearchParams(window.location.search);
    const preselectedEventId = params.get("eventId");

    try {
        const [galleryResponse, eventsResponse] = await Promise.all([
            fetch("/api/gallery"),
            fetch("/api/events")
        ]);

        if (!galleryResponse.ok) {
            throw new Error("Unable to load gallery media.");
        }

        allPublicGalleryItems = await galleryResponse.json();
        const events = eventsResponse.ok ? await eventsResponse.json() : [];
        populateGalleryEventDropdown(events, allPublicGalleryItems, preselectedEventId);
        applyGalleryFilters();
    } catch (error) {
        console.error("Gallery load error:", error);
        showStatusMessage(galleryGrid, "Unable to load event gallery right now.", true);
    }
}

if (gallerySearchInput) {
    gallerySearchInput.addEventListener("input", applyGalleryFilters);
}

if (galleryEventFilter) {
    galleryEventFilter.addEventListener("change", applyGalleryFilters);
}

galleryTypeTabs.forEach(function (tab) {
    tab.addEventListener("click", function () {
        galleryTypeTabs.forEach(function (btn) {
            btn.classList.remove("active");
        });
        tab.classList.add("active");
        selectedGalleryType = tab.dataset.mediaType || "all";
        applyGalleryFilters();
    });
});

initPublicGallery();
