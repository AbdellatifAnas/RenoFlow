"use strict";

const el = id => document.getElementById(id);

let loading = false;

const statuses = [

    {
        key: "newProjects",
        label: "New inquiries",
        color: "#174e40"
    },

    {
        key: "contactedProjects",
        label: "Contacted",
        color: "#367b68"
    },

    {
        key: "qualifiedProjects",
        label: "Qualified",
        color: "#729b89"
    },

    {
        key: "quotedProjects",
        label: "Quoted",
        color: "#b28b50"
    },

    {
        key: "acceptedProjects",
        label: "Accepted",
        color: "#c5a36d"
    },

    {
        key: "inProgressProjects",
        label: "In progress",
        color: "#587d99"
    },

    {
        key: "completedProjects",
        label: "Completed",
        color: "#458a61"
    },

    {
        key: "cancelledProjects",
        label: "Cancelled",
        color: "#b87b73"
    }
];

function formatNumber(number) {

    return new Intl.NumberFormat("en-US")
        .format(number);
}

function updateConnection(connected) {

    const dot = el("statusDot");

    dot.classList.remove("online", "offline");

    dot.classList.add(
        connected ? "online" : "offline"
    );

    el("connectionText").textContent =
        connected ? "Connected" : "Disconnected";
}

function validateStatistics(stats) {

    const requiredFields = [

        "totalCustomers",
        "totalProjects",

        ...statuses.map(status => status.key)
    ];

    if (!stats || typeof stats !== "object") {
        throw new Error("Invalid statistics response.");
    }

    for (const field of requiredFields) {

        if (!Number.isSafeInteger(stats[field])
            || stats[field] < 0) {

            throw new Error(
                "Invalid dashboard statistics."
            );
        }
    }

    const statusTotal = statuses.reduce(
        (sum, status) => sum + stats[status.key],
        0
    );

    if (statusTotal !== stats.totalProjects) {

        throw new Error(
            "Project statistics are inconsistent."
        );
    }
}

function updateCards(stats) {

    const fields = [

        "totalCustomers",
        "totalProjects",
        "newProjects",
        "inProgressProjects",
        "completedProjects",
        "acceptedProjects",
        "cancelledProjects"
    ];

    for (const field of fields) {

        el(field).textContent =
            formatNumber(stats[field]);
    }
}

function renderPipeline(stats) {

    const container = el("pipelineList");

    container.replaceChildren();

    for (const status of statuses) {

        const count = stats[status.key];

        const percentage =
            stats.totalProjects === 0
                ? 0
                : count / stats.totalProjects * 100;

        const row = document.createElement("div");
        row.className = "pipeline-row";

        const label = document.createElement("span");
        label.className = "pipeline-label";
        label.textContent = status.label;

        const track = document.createElement("div");
        track.className = "pipeline-track";

        track.title =
            `${status.label}: ${percentage.toFixed(1)}%`;

        const fill = document.createElement("div");
        fill.className = "pipeline-fill";

        fill.style.backgroundColor = status.color;
        fill.style.width = `${percentage}%`;

        const value = document.createElement("span");
        value.className = "pipeline-count";

        value.textContent = formatNumber(count);

        track.appendChild(fill);

        row.append(label, track, value);

        container.appendChild(row);
    }
}

function updateCompletion(stats) {

    const percentage =
        stats.totalProjects === 0
            ? 0
            : Math.round(
                stats.completedProjects /
                stats.totalProjects * 100
            );

    el("completionRate").textContent =
        `${percentage}%`;

    el("progressRing").style.setProperty(
        "--progress",
        `${percentage}%`
    );
}

function updateAttention(stats) {

    const title = el("attentionTitle");
    const text = el("attentionText");

    if (stats.newProjects > 0) {

        const count = stats.newProjects;

        title.textContent =
            count === 1
                ? "You have one new inquiry."
                : `You have ${count} new inquiries.`;

        text.textContent =
            "Review your latest renovation requests and plan your follow-ups.";

    } else if (stats.inProgressProjects > 0) {

        title.textContent =
            "Keep your active projects moving.";

        text.textContent =
            "Check your ongoing renovations and upcoming milestones.";

    } else if (stats.totalProjects === 0) {

        title.textContent =
            "Welcome to your workspace.";

        text.textContent =
            "Your first renovation inquiry will appear here.";

    } else {

        title.textContent =
            "You're up to date with new inquiries.";

        text.textContent =
            "There are no new inquiries waiting for review.";
    }
}

function updateTimestamp() {

    const time = new Intl.DateTimeFormat(
        "en-GB",
        {
            hour: "2-digit",
            minute: "2-digit",
            second: "2-digit"
        }
    ).format(new Date());

    el("lastUpdated").textContent =
        `Last updated at ${time}`;
}

async function loadDashboard() {

    if (loading) return;

    loading = true;

    const button = el("refreshButton");

    button.disabled = true;
    button.textContent = "Refreshing...";

    const controller = new AbortController();

    const timeout = setTimeout(
        () => controller.abort(),
        10000
    );

    try {

        const response = await fetch(
            "/api/dashboard/stats",
            {
                method: "GET",
                cache: "no-store",
                credentials: "same-origin",
                signal: controller.signal
            }
        );

        if (!response.ok) {

            throw new Error(
                `Dashboard request failed: ${response.status}`
            );
        }

        const stats = await response.json();

       validateStatistics(stats);

       updateCards(stats);

       renderPipeline(stats);

       updateCompletion(stats);

       updateAttention(stats);

       updateTimestamp();

       updateConnection(true);

       // Update inquiry pagination information

       totalInquiries = stats.totalProjects;

       const totalPages = Math.max(
           1,
           Math.ceil(totalInquiries / inquiryPageSize)
       );

       if (currentPage >= totalPages) {

           currentPage = totalPages - 1;
       }

       // Retrieve the latest customer inquiries

       await loadInquiries();
    } catch (error) {

        console.error(
            "Dashboard loading failed:",
            error
        );

        updateConnection(false);

        const banner = el("errorBanner");

        banner.textContent =
            "Unable to refresh your dashboard. Displayed figures may be outdated.";

        banner.hidden = false;

    } finally {

        clearTimeout(timeout);

        loading = false;

        button.disabled = false;
        button.textContent = "↻ Refresh";
    }
}
// =====================================
// CUSTOMER INQUIRY MANAGEMENT
// =====================================

let currentPage = 0;

let inquiryPageSize = 5;

let totalInquiries = 0;

let inquiryRequestNumber = 0;

let inquiryLoading = false;

let inquiryController = null;

const inquiryStatuses = {

    NEW: {
        label: "New",
        css: "status-new"
    },

    CONTACTED: {
        label: "Contacted",
        css: "status-contacted"
    },

    QUALIFIED: {
        label: "Qualified",
        css: "status-qualified"
    },

    QUOTED: {
        label: "Quoted",
        css: "status-quoted"
    },

    ACCEPTED: {
        label: "Accepted",
        css: "status-accepted"
    },

    IN_PROGRESS: {
        label: "In progress",
        css: "status-in-progress"
    },

    COMPLETED: {
        label: "Completed",
        css: "status-completed"
    },

    CANCELLED: {
        label: "Cancelled",
        css: "status-cancelled"
    }
};

// Generate customer initials

function getInitials(name) {

    if (!name || !name.trim()) {
        return "?";
    }

    const words = name.trim().split(/\s+/);

    return words
        .slice(0, 2)
        .map(word => word.charAt(0).toUpperCase())
        .join("");
}

// Assign consistent avatar colors

function getAvatarColor(name) {

    const colors = [
        "avatar-green",
        "avatar-gold",
        "avatar-blue",
        "avatar-purple"
    ];

    let hash = 0;

    for (const character of name) {

        hash = (
            hash + character.charCodeAt(0)
        ) % colors.length;
    }

    return colors[hash];
}

// Create safe text elements

function createTextElement(tag, className, text) {

    const element = document.createElement(tag);

    element.className = className;

    element.textContent = text;

    return element;
}

// Create the customer cell

function createCustomerCell(inquiry) {

    const cell = document.createElement("td");

    const wrapper = document.createElement("div");

    wrapper.className = "customer-cell";

    const name = inquiry.customerName || "Unknown";

    const avatar = createTextElement(
        "div",
        "customer-avatar " + getAvatarColor(name),
        getInitials(name)
    );

    avatar.setAttribute("aria-hidden", "true");

    const information = document.createElement("div");

  const customerName = createTextElement(
      "button",
      "customer-name inquiry-open-button",
      name
  );

  customerName.type = "button";

  customerName.setAttribute(
      "aria-label",
      "View project details for " + name
  );

  customerName.setAttribute(
      "aria-haspopup",
      "dialog"
  );

    const reference = createTextElement(
        "span",
        "customer-reference",
        "#" + inquiry.projectId.slice(0, 8).toUpperCase()
    );

    reference.title = inquiry.projectId;

    information.append(customerName, reference);

    wrapper.append(avatar, information);

    cell.appendChild(wrapper);

    return cell;
}

// Create the project cell

function createProjectCell(inquiry) {

    const cell = document.createElement("td");

    const projectName = createTextElement(
        "span",
        "project-name",
        inquiry.projectType || "Not specified"
    );

    const timeline = createTextElement(
        "span",
        "project-timeline",
        inquiry.timeline
            ? "Timeline: " + inquiry.timeline
            : "Timeline undecided"
    );

    cell.append(projectName, timeline);

    return cell;
}

// Create the budget cell

function createBudgetCell(inquiry) {

    const cell = document.createElement("td");

    const budget = createTextElement(
        "span",
        inquiry.budget
            ? "budget-value"
            : "not-provided",
        inquiry.budget || "Undecided"
    );

    cell.appendChild(budget);

    return cell;
}

// Create the location cell

function createLocationCell(inquiry) {

    const cell = document.createElement("td");

    cell.textContent =
        inquiry.location || "Not provided";

    return cell;
}

// Create the project status badge

function createStatusCell(inquiry) {

    const cell = document.createElement("td");

    const status = inquiryStatuses[inquiry.status] || {
        label: "Unknown",
        css: "status-unknown"
    };

    const badge = createTextElement(
        "span",
        "status-badge " + status.css,
        status.label
    );

    cell.appendChild(badge);

    return cell;
}

// Format date and time

function createDateCell(inquiry) {

    const cell = document.createElement("td");

    const date = new Date(inquiry.createdAt);

    if (Number.isNaN(date.getTime())) {

        cell.textContent = "Unavailable";

        return cell;
    }

    const formattedDate = new Intl.DateTimeFormat(
        "en-GB",
        {
            day: "numeric",
            month: "short",
            year: "numeric"
        }
    ).format(date);

    const formattedTime = new Intl.DateTimeFormat(
        "en-GB",
        {
            hour: "2-digit",
            minute: "2-digit"
        }
    ).format(date);

    const dateElement = createTextElement(
        "span",
        "inquiry-date",
        formattedDate
    );

    const timeElement = createTextElement(
        "span",
        "inquiry-time",
        formattedTime
    );

    cell.append(dateElement, timeElement);

    return cell;
}

// Display empty or loading messages

function showInquiryMessage(message) {

    const body = el("inquiryTableBody");

    const row = document.createElement("tr");

    const cell = createTextElement(
        "td",
        "table-message",
        message
    );

    cell.colSpan = 6;

    row.appendChild(cell);

    body.replaceChildren(row);
}

// Render inquiry table

function renderInquiries(inquiries) {

    const body = el("inquiryTableBody");

    if (inquiries.length === 0) {

        showInquiryMessage(
            "No inquiries to display."
        );

        return;
    }

    const fragment = document.createDocumentFragment();

    for (const inquiry of inquiries) {

        const row = document.createElement("tr");

        row.dataset.projectId = inquiry.projectId;

        row.append(
            createCustomerCell(inquiry),
            createProjectCell(inquiry),
            createBudgetCell(inquiry),
            createLocationCell(inquiry),
            createStatusCell(inquiry),
            createDateCell(inquiry)
        );

        fragment.appendChild(row);
    }

    body.replaceChildren(fragment);
}

// Update pagination controls

function updatePagination() {

    const totalPages = Math.max(
        1,
        Math.ceil(totalInquiries / inquiryPageSize)
    );

    el("pageIndicator").textContent =
        `Page ${currentPage + 1} of ${totalPages}`;

    el("previousPage").disabled =
        inquiryLoading || currentPage === 0;

    el("nextPage").disabled =
        inquiryLoading || currentPage + 1 >= totalPages;

    el("pageSize").disabled = inquiryLoading;
}

// Retrieve inquiries from Spring Boot

async function loadInquiries() {

    const requestNumber = ++inquiryRequestNumber;

    if (inquiryController) {
        inquiryController.abort();
    }

    inquiryController = new AbortController();

    const controller = inquiryController;

    const timeout = setTimeout(
        () => controller.abort(),
        10000
    );

    inquiryLoading = true;

    updatePagination();

    const errorBanner = el("inquiryError");

    errorBanner.hidden = true;

    try {

        const url =
            `/api/dashboard/inquiries?page=${currentPage}` +
            `&size=${inquiryPageSize}`;

        const response = await fetch(url, {

            method: "GET",

            cache: "no-store",

            credentials: "same-origin",

            signal: controller.signal
        });

        if (!response.ok) {

            throw new Error(
                `Inquiry request failed: ${response.status}`
            );
        }

        const inquiries = await response.json();

        if (requestNumber !== inquiryRequestNumber) {
            return;
        }

        if (!Array.isArray(inquiries)) {

            throw new Error(
                "Invalid inquiry response."
            );
        }

        renderInquiries(inquiries);

        if (inquiries.length === 0) {

            el("inquiryCount").textContent =
                "No inquiries on this page";

        } else {

            const start =
                currentPage * inquiryPageSize + 1;

            const end =
                start + inquiries.length - 1;

            el("inquiryCount").textContent =
                `Showing ${start}–${end} of ${totalInquiries} inquiries`;
        }

    } catch (error) {

        if (requestNumber !== inquiryRequestNumber) {
            return;
        }

        console.error(
            "Inquiry loading failed:",
            error
        );

        showInquiryMessage(
            "Inquiries could not be loaded."
        );

        el("inquiryCount").textContent =
            "Data unavailable";

        errorBanner.textContent =
            "Unable to retrieve customer inquiries. Please refresh.";

        errorBanner.hidden = false;

    } finally {

        clearTimeout(timeout);

        if (requestNumber === inquiryRequestNumber) {

            inquiryLoading = false;

            updatePagination();
        }
    }
}

// Previous page

el("previousPage").addEventListener("click", () => {

    if (inquiryLoading || currentPage === 0) return;

    currentPage--;

    showInquiryMessage("Loading inquiries...");

    loadInquiries();
});

// Next page

el("nextPage").addEventListener("click", () => {

    if (inquiryLoading) return;

    if ((currentPage + 1) * inquiryPageSize >= totalInquiries) {
        return;
    }

    currentPage++;

    showInquiryMessage("Loading inquiries...");

    loadInquiries();
});

// Change the number of displayed inquiries

el("pageSize").addEventListener("change", event => {

    inquiryPageSize = Number(event.target.value);

    currentPage = 0;

    showInquiryMessage("Loading inquiries...");

    loadInquiries();
});
// Manual refresh

el("refreshButton").addEventListener(
    "click",
    loadDashboard
);

// Sidebar navigation

document.querySelectorAll(".nav-link")
    .forEach(link => {

        link.addEventListener("click", () => {

            document.querySelectorAll(".nav-link")
                .forEach(item => {
                    item.classList.remove("active");
                });

            link.classList.add("active");
        });
    });

// Refresh when returning to the dashboard

document.addEventListener(
    "visibilitychange",
    () => {

        if (!document.hidden) {
            loadDashboard();
        }
    }
);

// Automatically refresh every 30 seconds

setInterval(() => {

    if (!document.hidden) {
        loadDashboard();
    }

}, 30000);

// Initial dashboard loading

loadDashboard();