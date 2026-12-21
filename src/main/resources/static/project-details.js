"use strict";

const projectDrawer = document.getElementById("projectDrawer");

let activeProjectRequest = null;

let currentProjectId = null;

let drawerCloseTimer = null;

let lastOpenedProjectId = null;

// Open the project drawer

async function openProjectDrawer(projectId) {

    clearTimeout(drawerCloseTimer);

    if (activeProjectRequest) {
        activeProjectRequest.abort();
    }

    const controller = new AbortController();

    activeProjectRequest = controller;

    currentProjectId = null;

    lastOpenedProjectId = projectId;

    el("drawerLoading").hidden = false;

    el("drawerContent").hidden = true;

    el("drawerError").hidden = true;

    el("copyFeedback").textContent = "";

    document.body.classList.add("drawer-open");

    if (!projectDrawer.open) {
        projectDrawer.showModal();
    }

    projectDrawer.scrollTop = 0;

    requestAnimationFrame(() => {

        if (activeProjectRequest === controller) {

            projectDrawer.classList.add("is-open");
        }
    });

    const timeout = setTimeout(
        () => controller.abort(),
        10000
    );

    try {

        const response = await fetch(

            "/api/dashboard/projects/" +
            encodeURIComponent(projectId),

            {
                method: "GET",
                cache: "no-store",
                credentials: "same-origin",
                signal: controller.signal
            }
        );

        if (response.status === 404) {

            throw new Error(
                "This project could not be found."
            );
        }

        if (!response.ok) {

            throw new Error(
                "Unable to retrieve project information."
            );
        }

        const project = await response.json();

        if (activeProjectRequest !== controller) {
            return;
        }

        if (!project ||
            project.projectId !== projectId ||
            !Array.isArray(project.tasks)) {

            throw new Error(
                "Invalid project information received."
            );
        }

        currentProjectId = project.projectId;

        renderProjectDetails(project);

        el("drawerLoading").hidden = true;

        el("drawerContent").hidden = false;

    } catch (error) {

        if (activeProjectRequest !== controller) {
            return;
        }

        el("drawerLoading").hidden = true;

        el("drawerContent").hidden = true;

        el("drawerError").hidden = false;

        el("drawerError").textContent =
            error.name === "AbortError"
                ? "The request timed out. Please try again."
                : error.message;

    } finally {

        clearTimeout(timeout);
    }
}

// Render complete project information

function renderProjectDetails(project) {

    el("drawerCustomerName").textContent =
        project.customerName || "Unknown customer";

    el("drawerAvatar").textContent =
        getInitials(project.customerName);

    el("drawerProjectType").textContent =
        project.projectType || "Not specified";

    el("drawerBudget").textContent =
        project.budget || "Undecided";

    el("drawerLocation").textContent =
        project.location || "Not provided";

    el("drawerTimeline").textContent =
        project.timeline || "Undecided";

    el("drawerMaterials").textContent =
        project.materials || "Not provided";

    el("drawerReference").textContent =
        project.projectId;

    renderProjectStatus(project.status);

    renderContactInformation(project);

    renderProjectTasks(project.tasks);

    renderProjectDate(project.createdAt);
}

// Display status badge

function renderProjectStatus(status) {

    const config = inquiryStatuses[status] || {

        label: "Unknown",
        css: "status-unknown"
    };

    const badge = el("drawerStatus");

    badge.className =
        "status-badge " + config.css;

    badge.textContent = config.label;
}

// Display email and phone

function renderContactInformation(project) {

    const email = el("drawerEmail");

    const phone = el("drawerPhone");

    email.removeAttribute("href");

    phone.removeAttribute("href");

    if (project.email) {

        email.textContent = project.email;

        email.href =
            "mailto:" + encodeURIComponent(project.email);

    } else {

        email.textContent = "Not provided";
    }

    if (project.phone) {

        phone.textContent = project.phone;

        const cleanedPhone =
            project.phone.replace(/[^\d+]/g, "");

        phone.href = "tel:" + cleanedPhone;

    } else {

        phone.textContent = "Not provided";
    }
}

// Display renovation tasks

function renderProjectTasks(tasks) {

    const container = el("drawerTasks");

    container.replaceChildren();

    el("drawerTaskCount").textContent =
        tasks.length === 1
            ? "1 task"
            : `${tasks.length} tasks`;

    if (tasks.length === 0) {

        const empty = document.createElement("li");

        empty.className = "empty-task-message";

        empty.textContent =
            "No individual renovation tasks were provided.";

        container.appendChild(empty);

        return;
    }

    for (const task of tasks) {

        const row = document.createElement("li");

        row.className = "drawer-task";

        const number = createTextElement(
            "span",
            "task-number",
            String(task.position)
        );

        const information = document.createElement("div");

        information.className = "task-information";

        const description = createTextElement(
            "span",
            "task-description",
            task.description
        );

        const formattedStatus =
            (task.status || "UNKNOWN")
                .toLowerCase()
                .replaceAll("_", " ");

        const status = createTextElement(
            "span",
            "task-status",
            formattedStatus.charAt(0).toUpperCase()
                + formattedStatus.slice(1)
        );

        information.append(description, status);

        row.append(number, information);

        container.appendChild(row);
    }
}

// Format submission date

function renderProjectDate(createdAt) {

    const date = new Date(createdAt);

    if (Number.isNaN(date.getTime())) {

        el("drawerCreatedAt").textContent =
            "Unavailable";

        return;
    }

    el("drawerCreatedAt").textContent =
        new Intl.DateTimeFormat(
            "en-GB",
            {
                day: "numeric",
                month: "long",
                year: "numeric",
                hour: "2-digit",
                minute: "2-digit"
            }
        ).format(date);
}

// Close the project drawer

function closeProjectDrawer() {

    if (activeProjectRequest) {

        activeProjectRequest.abort();

        activeProjectRequest = null;
    }

    projectDrawer.classList.remove("is-open");

    currentProjectId = null;

    clearTimeout(drawerCloseTimer);

    const reducedMotion = window.matchMedia(
        "(prefers-reduced-motion: reduce)"
    ).matches;

    drawerCloseTimer = setTimeout(() => {

        projectDrawer.close();

        document.body.classList.remove("drawer-open");

        const rows = document.querySelectorAll(
            "#inquiryTableBody tr[data-project-id]"
        );

        for (const row of rows) {

            if (row.dataset.projectId === lastOpenedProjectId) {

                row.querySelector(".inquiry-open-button")
                    ?.focus({ preventScroll: true });

                break;
            }
        }

    }, reducedMotion ? 0 : 320);
}

// Detect clicks on inquiry rows

el("inquiryTableBody").addEventListener(
    "click",
    event => {

        const row = event.target.closest(
            "tr[data-project-id]"
        );

        if (!row) return;

        const projectId = row.dataset.projectId;

        openProjectDrawer(projectId);
    }
);

// Close button

el("closeDrawer").addEventListener(
    "click",
    closeProjectDrawer
);

// Escape key

projectDrawer.addEventListener(
    "cancel",
    event => {

        event.preventDefault();

        closeProjectDrawer();
    }
);

// Close when clicking outside the drawer

projectDrawer.addEventListener(
    "click",
    event => {

        if (event.target !== projectDrawer) return;

        const bounds =
            projectDrawer.getBoundingClientRect();

        if (event.clientX < bounds.left ||
            event.clientX > bounds.right ||
            event.clientY < bounds.top ||
            event.clientY > bounds.bottom) {

            closeProjectDrawer();
        }
    }
);

// Copy project reference

el("copyReference").addEventListener(
    "click",
    async () => {

        if (!currentProjectId) return;

        const reference = currentProjectId;

        try {

            await navigator.clipboard.writeText(
                reference
            );

            if (reference === currentProjectId) {

                el("copyFeedback").textContent =
                    "Reference copied successfully.";
            }

        } catch (error) {

            el("copyFeedback").textContent =
                "Please select and copy the reference manually.";
        }
    }
);