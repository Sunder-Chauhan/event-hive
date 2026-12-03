// Shared rendering and lightbox helpers for EventHive photo/video gallery items

let galleryLightboxItems = [];
let galleryLightboxIndex = 0;

function formatGalleryFileSize(bytes) {
    const value = Number(bytes || 0);
    if (!value || value <= 0) {
        return "";
    }
    if (value >= 1024 * 1024) {
        return (value / (1024 * 1024)).toFixed(1) + " MB";
    }
    return Math.max(1, Math.round(value / 1024)) + " KB";
}

function buildGalleryMetaText(item) {
    const parts = [];
    if (item.uploadedByName) {
        const roleSuffix = item.uploadedByRole === "ADMIN" ? " (Admin)" : "";
        parts.push("By " + item.uploadedByName + roleSuffix);
    }
    if (item.createdAt) {
        parts.push(formatEventDate(item.createdAt));
    }
    const sizeLabel = formatGalleryFileSize(item.fileSize);
    if (sizeLabel) {
        parts.push(sizeLabel);
    }
    return parts.join(" | ");
}

function ensureGalleryLightboxModal() {
    let modal = document.getElementById("galleryLightboxModal");
    if (modal) {
        return modal;
    }

    modal = document.createElement("div");
    modal.id = "galleryLightboxModal";
    modal.className = "gallery-lightbox hidden";
    modal.setAttribute("role", "dialog");
    modal.setAttribute("aria-modal", "true");
    modal.setAttribute("aria-labelledby", "galleryLightboxTitle");

    const dialog = document.createElement("div");
    dialog.className = "gallery-lightbox-dialog";

    const header = document.createElement("div");
    header.className = "gallery-lightbox-header";

    const title = document.createElement("h3");
    title.id = "galleryLightboxTitle";
    title.textContent = "Event Media";

    const closeBtn = document.createElement("button");
    closeBtn.type = "button";
    closeBtn.id = "galleryLightboxCloseBtn";
    closeBtn.className = "faq-close-btn";
    closeBtn.setAttribute("aria-label", "Close media preview");
    closeBtn.textContent = "x";

    header.appendChild(title);
    header.appendChild(closeBtn);

    const stage = document.createElement("div");
    stage.id = "galleryLightboxStage";
    stage.className = "gallery-lightbox-stage";

    const footer = document.createElement("div");
    footer.className = "gallery-lightbox-footer";

    const metaWrap = document.createElement("div");
    metaWrap.className = "gallery-lightbox-meta";

    const captionHeading = document.createElement("h4");
    captionHeading.id = "galleryLightboxCaption";

    const metaText = document.createElement("p");
    metaText.id = "galleryLightboxMeta";

    metaWrap.appendChild(captionHeading);
    metaWrap.appendChild(metaText);

    const navWrap = document.createElement("div");
    navWrap.className = "gallery-lightbox-nav";

    const prevBtn = document.createElement("button");
    prevBtn.type = "button";
    prevBtn.id = "galleryLightboxPrevBtn";
    prevBtn.className = "btn btn-secondary btn-sm";
    prevBtn.textContent = "Previous";

    const nextBtn = document.createElement("button");
    nextBtn.type = "button";
    nextBtn.id = "galleryLightboxNextBtn";
    nextBtn.className = "btn btn-secondary btn-sm";
    nextBtn.textContent = "Next";

    const eventLink = document.createElement("a");
    eventLink.id = "galleryLightboxEventLink";
    eventLink.className = "btn btn-primary btn-sm";
    eventLink.textContent = "View Event";

    navWrap.appendChild(prevBtn);
    navWrap.appendChild(nextBtn);
    navWrap.appendChild(eventLink);

    footer.appendChild(metaWrap);
    footer.appendChild(navWrap);

    dialog.appendChild(header);
    dialog.appendChild(stage);
    dialog.appendChild(footer);
    modal.appendChild(dialog);
    document.body.appendChild(modal);

    closeBtn.addEventListener("click", closeGalleryLightbox);
    modal.addEventListener("click", function (event) {
        if (event.target === modal) {
            closeGalleryLightbox();
        }
    });
    prevBtn.addEventListener("click", function () {
        stepGalleryLightbox(-1);
    });
    nextBtn.addEventListener("click", function () {
        stepGalleryLightbox(1);
    });
    document.addEventListener("keydown", function (event) {
        if (modal.classList.contains("hidden")) {
            return;
        }
        if (event.key === "Escape") {
            closeGalleryLightbox();
        } else if (event.key === "ArrowLeft") {
            stepGalleryLightbox(-1);
        } else if (event.key === "ArrowRight") {
            stepGalleryLightbox(1);
        }
    });

    return modal;
}

function clearGalleryLightboxMedia() {
    const stage = document.getElementById("galleryLightboxStage");
    if (!stage) {
        return;
    }
    const video = stage.querySelector("video");
    if (video) {
        video.pause();
        video.removeAttribute("src");
        video.load();
    }
    stage.innerHTML = "";
}

function closeGalleryLightbox() {
    const modal = document.getElementById("galleryLightboxModal");
    if (!modal) {
        return;
    }
    clearGalleryLightboxMedia();
    modal.classList.add("hidden");
}

function stepGalleryLightbox(delta) {
    if (galleryLightboxItems.length <= 1) {
        return;
    }
    galleryLightboxIndex = (galleryLightboxIndex + delta + galleryLightboxItems.length) % galleryLightboxItems.length;
    renderGalleryLightboxItem();
}

function renderGalleryLightboxItem() {
    const item = galleryLightboxItems[galleryLightboxIndex];
    if (!item) {
        return;
    }

    const title = document.getElementById("galleryLightboxTitle");
    const stage = document.getElementById("galleryLightboxStage");
    const captionEl = document.getElementById("galleryLightboxCaption");
    const metaEl = document.getElementById("galleryLightboxMeta");
    const prevBtn = document.getElementById("galleryLightboxPrevBtn");
    const nextBtn = document.getElementById("galleryLightboxNextBtn");
    const eventLink = document.getElementById("galleryLightboxEventLink");

    title.textContent = (item.eventName || "Event Media") + " (" + (galleryLightboxIndex + 1) + " of " + galleryLightboxItems.length + ")";
    captionEl.textContent = item.caption || item.originalFileName || "Event Highlight";
    metaEl.textContent = buildGalleryMetaText(item);
    eventLink.href = "/event-details.html?id=" + encodeURIComponent(item.eventId);

    const disableNav = galleryLightboxItems.length <= 1;
    prevBtn.disabled = disableNav;
    nextBtn.disabled = disableNav;

    clearGalleryLightboxMedia();

    if ((item.mediaType || "").toUpperCase() === "VIDEO") {
        const video = document.createElement("video");
        video.src = item.mediaUrl;
        video.controls = true;
        video.playsInline = true;
        video.preload = "metadata";
        stage.appendChild(video);
    } else {
        const img = document.createElement("img");
        img.src = item.mediaUrl;
        img.alt = item.caption || item.eventName || "Event photo";
        stage.appendChild(img);
    }
}

function openGalleryLightbox(items, startIndex) {
    if (!Array.isArray(items) || items.length === 0) {
        return;
    }
    ensureGalleryLightboxModal();
    galleryLightboxItems = items;
    galleryLightboxIndex = Math.max(0, Math.min(startIndex || 0, items.length - 1));
    renderGalleryLightboxItem();
    document.getElementById("galleryLightboxModal").classList.remove("hidden");
}

// Create one responsive gallery card for public gallery, event details, or dashboards
function createGalleryCard(item, index, allItems, options) {
    const opts = options || {};
    const isVideo = (item.mediaType || "").toUpperCase() === "VIDEO";

    const card = document.createElement("article");
    card.className = "gallery-card";

    const mediaWrap = document.createElement("div");
    mediaWrap.className = "gallery-media-wrap";
    mediaWrap.tabIndex = 0;
    mediaWrap.setAttribute("role", "button");
    mediaWrap.setAttribute("aria-label", "Preview " + (isVideo ? "video" : "photo") + " for " + (item.eventName || "event"));

    if (isVideo && opts.inlineVideoControls) {
        const video = document.createElement("video");
        video.src = item.mediaUrl;
        video.controls = true;
        video.preload = "metadata";
        video.playsInline = true;
        mediaWrap.appendChild(video);
    } else if (isVideo) {
        const video = document.createElement("video");
        video.src = item.mediaUrl;
        video.muted = true;
        video.preload = "metadata";
        video.playsInline = true;
        mediaWrap.appendChild(video);

        const playChip = document.createElement("span");
        playChip.className = "gallery-play-chip";
        playChip.textContent = "Play Video";
        mediaWrap.appendChild(playChip);
    } else {
        const img = document.createElement("img");
        img.src = item.mediaUrl;
        img.alt = item.caption || item.eventName || "Event photo";
        img.loading = "lazy";
        mediaWrap.appendChild(img);
    }

    const typeBadge = document.createElement("span");
    typeBadge.className = "gallery-type-badge";
    typeBadge.textContent = isVideo ? "VIDEO" : "PHOTO";
    mediaWrap.appendChild(typeBadge);

    if (!opts.inlineVideoControls) {
        mediaWrap.addEventListener("click", function () {
            openGalleryLightbox(allItems, index);
        });
        mediaWrap.addEventListener("keydown", function (event) {
            if (event.key === "Enter" || event.key === " ") {
                event.preventDefault();
                openGalleryLightbox(allItems, index);
            }
        });
    }

    const body = document.createElement("div");
    body.className = "gallery-card-body";

    const topRow = document.createElement("div");
    topRow.className = "gallery-card-top";

    const eventLink = document.createElement("a");
    eventLink.className = "gallery-event-link";
    eventLink.href = "/event-details.html?id=" + encodeURIComponent(item.eventId);
    eventLink.textContent = item.eventName || "Campus Event";
    topRow.appendChild(eventLink);

    if (opts.showApprovalStatus && item.eventApprovalStatus) {
        const statusBadge = document.createElement("span");
        const statusText = String(item.eventApprovalStatus).toUpperCase();
        statusBadge.className = "status-badge " + getApprovalBadgeClass(statusText);
        statusBadge.textContent = statusText;
        topRow.appendChild(statusBadge);
    }

    const captionEl = document.createElement("p");
    captionEl.className = "gallery-card-caption";
    captionEl.textContent = item.caption || item.originalFileName || "Event highlight";

    const metaEl = document.createElement("p");
    metaEl.className = "gallery-card-meta";
    metaEl.textContent = buildGalleryMetaText(item);

    body.appendChild(topRow);
    body.appendChild(captionEl);
    body.appendChild(metaEl);

    if (typeof opts.onDelete === "function" || opts.inlineVideoControls) {
        const actions = document.createElement("div");
        actions.className = "gallery-card-actions";

        const previewBtn = document.createElement("button");
        previewBtn.type = "button";
        previewBtn.className = "btn btn-secondary btn-sm";
        previewBtn.textContent = "Preview";
        previewBtn.addEventListener("click", function () {
            openGalleryLightbox(allItems, index);
        });
        actions.appendChild(previewBtn);

        if (typeof opts.onDelete === "function") {
            const deleteBtn = document.createElement("button");
            deleteBtn.type = "button";
            deleteBtn.className = "btn btn-danger btn-sm";
            deleteBtn.textContent = "Delete";
            deleteBtn.addEventListener("click", function () {
                opts.onDelete(item, deleteBtn);
            });
            actions.appendChild(deleteBtn);
        }

        body.appendChild(actions);
    }

    card.appendChild(mediaWrap);
    card.appendChild(body);
    return card;
}
