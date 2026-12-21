const el = id => document.getElementById(id);

const form = el("chatForm");
const field = el("message");
const send = el("send");
const review = el("review");
const dialog = el("reviewDialog");
const details = el("details");
const confirmButton = el("confirm");
const issue = el("issue");

const taskList = el("taskList");
const newTask = el("newTask");
const taskError = el("taskError");

let previewId;
let saving = false;

// Server status

async function checkServer() {
    try {
        const response = await fetch("/api/health");

        if (!response.ok || (await response.json()).status !== "RUNNING") {
            throw new Error();
        }

        el("status").textContent = "Server online";
    } catch {
        el("status").textContent = "Server unavailable";
    }
}

checkServer();

// Chat bubbles and loading messages

function bubble(text, className = "") {
    const item = document.createElement("div");
    item.className = "bubble " + className;
    item.textContent = text;

    el("log").append(item);
    el("log").scrollTop = el("log").scrollHeight;

    return item;
}

function getLoadingMessage(message) {
    const text = message.toLowerCase();

    if (/\b(budget|price|cost)\b/.test(text)) {
        return "Keeping your budget in mind";
    }

    if (text.includes("kitchen")) return "Thinking about your kitchen";
    if (text.includes("bathroom")) return "Thinking about your bathroom";
    if (text.includes("bedroom")) return "Thinking about your bedroom";

    if (/\b(hello|hi)\b/.test(text)) {
        return "Happy to help with your project";
    }

    const messages = [
        "Let me think that through",
        "Taking a closer look at your ideas",
        "Considering your preferences",
        "Thinking through the details",
        "Let me give that some thought"
    ];

    return messages[Math.floor(Math.random() * messages.length)];
}

function showLoadingIndicator(message) {
    const waiting = bubble("", "loading");
    const label = document.createElement("span");
    label.textContent = getLoadingMessage(message);

    const dots = document.createElement("span");
    dots.className = "loading-dots";
    dots.setAttribute("aria-hidden", "true");

    for (let i = 0; i < 3; i++) {
        dots.append(document.createElement("span"));
    }

    waiting.append(label, dots);
    el("log").scrollTop = el("log").scrollHeight;

    const timer = setTimeout(() => {
        label.textContent = "Thanks for your patience";
    }, 8000);

    return {
        remove() {
            clearTimeout(timer);
            waiting.remove();
        }
    };
}

// Sending messages

function setChatBusy(busy) {
    send.disabled = busy;
    review.disabled = busy;
    field.readOnly = busy;
}

field.addEventListener("keydown", event => {
    if (event.key === "Enter" && !event.shiftKey && !event.isComposing) {
        event.preventDefault();
        if (!send.disabled) form.requestSubmit();
    }
});

form.addEventListener("submit", async event => {
    event.preventDefault();

    const message = field.value.trim();
    if (!message || send.disabled) return;

    field.value = "";
    setChatBusy(true);
    el("error").textContent = "";

    const outgoing = bubble(message, "user");
    const waiting = showLoadingIndicator(message);

    try {
        const response = await fetch("/api/chat", {
            method: "POST",
            credentials: "same-origin",
            headers: { "Content-Type": "application/json" },
            body: JSON.stringify({ message })
        });

        if (!response.ok) throw new Error();

        const data = await response.json();

        if (typeof data.reply !== "string" || !data.reply.trim()) {
            throw new Error();
        }

        waiting.remove();
        bubble(data.reply);
        review.hidden = false;
        el("receipt").textContent = "";
    } catch {
        waiting.remove();
        outgoing.remove();
        field.value = message;

        el("error").textContent =
            "No reply received. Your message has been restored.";

        checkServer();
    } finally {
        setChatBusy(false);
        field.focus();
    }
});

// Photo comparison and local photo preview

el("compare").oninput = event => {
    el("room").style.setProperty("--split", event.target.value + "%");
};

const picker = el("picker");
const photo = el("photo");
const initialNote = el("note").textContent;

el("choose").onclick = () => picker.click();

picker.onchange = async () => {
    const file = picker.files[0];
    if (!file) return;

    picker.value = "";

    const allowed = ["image/jpeg", "image/png", "image/webp"];

    if (!allowed.includes(file.type) || file.size > 10 * 1024 * 1024) {
        el("note").textContent = "Choose a JPEG, PNG or WebP up to 10 MB.";
        return;
    }

    const url = URL.createObjectURL(file);

    try {
        const test = new Image();
        test.src = url;
        await test.decode();

        if (photo.src) URL.revokeObjectURL(photo.src);

        photo.src = url;
        photo.hidden = false;
        el("room").classList.add("custom");
        el("reset").hidden = false;

        el("note").textContent =
            "Local preview only. The AI cannot see or edit this photo yet.";
    } catch {
        URL.revokeObjectURL(url);
        el("note").textContent = "Could not read that image. Try another photo.";
    }
};

el("reset").onclick = () => {
    if (photo.src) URL.revokeObjectURL(photo.src);

    photo.removeAttribute("src");
    photo.hidden = true;
    el("room").classList.remove("custom");
    el("reset").hidden = true;
    el("note").textContent = initialNote;
};

// Editable task list

function cleanTask(value) {
    return value.trim().replace(/\s+/g, " ");
}

function taskInputs() {
    return [...taskList.querySelectorAll("input")];
}

function updateTaskCount() {
    const rows = [...taskList.children];
    const count = rows.length;

    el("taskCount").textContent = count === 1 ? "1 task" : `${count} tasks`;
    el("emptyTasks").hidden = count > 0;

    rows.forEach((row, index) => {
        const number = index + 1;

        row.querySelector(".taskNumber").textContent = number;

        row.querySelector("input").setAttribute(
            "aria-label", `Renovation task ${number}`
        );

        row.querySelector("button").setAttribute(
            "aria-label", `Remove task ${number}`
        );
    });
}

function createTaskRow(value) {
    const row = document.createElement("li");
    row.className = "taskRow";

    const number = document.createElement("span");
    number.className = "taskNumber";
    number.setAttribute("aria-hidden", "true");

    const input = document.createElement("input");
    input.type = "text";
    input.maxLength = 200;
    input.value = value;

    input.addEventListener("input", () => {
        taskError.textContent = "";
    });

    input.addEventListener("keydown", event => {
        if (event.key === "Enter" && !event.isComposing) {
            event.preventDefault();
            newTask.focus();
        }
    });

    const remove = document.createElement("button");
    remove.type = "button";
    remove.className = "deleteTask";
    remove.title = "Remove task";

    // Only the fixed icon uses markup. Customer text goes into input.value.
    remove.innerHTML = `
        <svg viewBox="0 0 24 24" fill="none" stroke="currentColor"
             stroke-width="1.8" stroke-linecap="round"
             stroke-linejoin="round" aria-hidden="true">
            <path d="M3 6h18M9 6V3h6v3M5 6l1 15h12l1-15M10 10v7M14 10v7"/>
        </svg>`;

    remove.onclick = () => {
        if (saving) return;

        const next = row.nextElementSibling || row.previousElementSibling;
        row.remove();
        taskError.textContent = "";
        updateTaskCount();

        if (next) next.querySelector("input").focus();
        else newTask.focus();
    };

    row.append(number, input, remove);
    taskList.append(row);
}

function showTasks(tasks) {
    taskList.replaceChildren();
    newTask.value = "";
    taskError.textContent = "";

    for (const task of tasks) {
        createTaskRow(task);
    }

    updateTaskCount();
}

function taskProblem(message, input) {
    taskError.textContent = message;
    input.focus();
    return null;
}

function readTasks() {
    const tasks = [];
    const seen = new Set();

    for (const input of taskInputs()) {
        const value = cleanTask(input.value);
        const key = value.toLowerCase();

        if (!value) {
            return taskProblem("Fill in the empty task or remove it.", input);
        }

        if (value.length > 200) {
            return taskProblem("Keep each task within 200 characters.", input);
        }

        if (seen.has(key)) {
            return taskProblem("This task appears twice. Edit or remove it.", input);
        }

        seen.add(key);
        tasks.push(value);
    }

    return tasks;
}

function addTask() {
    if (saving) return;

    const value = cleanTask(newTask.value);

    if (!value) {
        taskProblem("Enter a task first.", newTask);
        return;
    }

    const tasks = readTasks();
    if (tasks === null) return;

    if (tasks.some(task => task.toLowerCase() === value.toLowerCase())) {
        taskProblem("That task is already on your list.", newTask);
        return;
    }

    createTaskRow(value);
    updateTaskCount();

    newTask.value = "";
    taskError.textContent = "";
    newTask.focus();
}

el("addTask").onclick = addTask;

newTask.addEventListener("input", () => {
    taskError.textContent = "";
});

newTask.addEventListener("keydown", event => {
    if (event.key === "Enter" && !event.isComposing) {
        event.preventDefault();
        addTask();
    }
});

// Load the review form from the current Spring session

review.onclick = async () => {
    if (send.disabled) return;

    if (field.value.trim()) {
        el("error").textContent =
            "Send or clear your unsent message before reviewing.";
        return;
    }

    setChatBusy(true);
    review.textContent = "Preparing your draft…";
    el("error").textContent = "";

    try {
        const response = await fetch("/api/leads/preview", {
            method: "POST",
            credentials: "same-origin"
        });

        if (response.status === 409) {
            throw new Error("No active conversation. Send a message first.");
        }

        if (!response.ok) throw new Error("Could not load the draft.");

        const preview = await response.json();

        if (!preview.id || !preview.draft ||
            !Array.isArray(preview.draft.tasks) ||
            !preview.draft.tasks.every(task => typeof task === "string")) {
            throw new Error("The server did not return a valid task list.");
        }

        previewId = preview.id;

        for (const input of details.querySelectorAll(".fields input")) {
            input.value = preview.draft[input.name] ?? "";
        }

        showTasks(preview.draft.tasks);

        el("guide").textContent = preview.manual
            ? "Some details could not be extracted. Check every field and task."
            : "Check your details and tasks. Going back to chat discards form edits.";

        issue.textContent = "";
        dialog.showModal();
        dialog.scrollTop = 0;
    } catch (error) {
        el("error").textContent = error.message;
    } finally {
        setChatBusy(false);
        review.textContent = "Review inquiry";
    }
};

function closeReview() {
    if (!saving) dialog.close();
}

el("cancel").onclick = closeReview;
el("closeReview").onclick = closeReview;

dialog.addEventListener("cancel", event => {
    if (saving) event.preventDefault();
});

// Save the customer's final version

function setSaving(busy) {
    saving = busy;

    for (const control of details.querySelectorAll("input, button")) {
        control.disabled = busy;
    }

    confirmButton.textContent = busy ? "Saving…" : "Confirm and save";
}

details.onsubmit = async event => {

    event.preventDefault();

    if (saving) return;

    issue.textContent = "";
    taskError.textContent = "";

    // Check for unfinished task input

    if (newTask.value.trim()) {

        taskProblem(
            "Press + Add or clear this task before saving.",
            newTask
        );

        return;
    }

    // Read renovation tasks

    const tasks = readTasks();

    if (tasks === null) return;

    // Collect customer information

    const draft = Object.fromEntries(
        [...new FormData(details)].map(([key, value]) => [
            key,
            value.trim() || null
        ])
    );

    draft.tasks = tasks;

    // Validate required information

    if (!draft.name ||
        !draft.project ||
        !(draft.email || draft.phone)) {

        issue.textContent =
            "Enter your name, project and either email or phone.";

        return;
    }

    setSaving(true);

    try {

        // Send the confirmed inquiry to Spring Boot

        const response = await fetch("/api/leads/confirm", {

            method: "POST",

            credentials: "same-origin",

            headers: {
                "Content-Type": "application/json"
            },

            body: JSON.stringify({
                id: previewId,
                draft: draft,
                confirmed: true
            })
        });

        // Invalid customer information

        if (response.status === 400) {

            throw new Error(
                "Please check your contact details and renovation tasks."
            );
        }

        // Expired or changed inquiry

        if (response.status === 409) {

            throw new Error(
                "This draft expired or changed. Please review it again."
            );
        }

        // Database unavailable

        if (response.status === 503) {

            throw new Error(
                "We couldn't confirm your inquiry. Please try again with the same details."
            );
        }

        // Other server errors

        if (!response.ok) {

            throw new Error(
                "We couldn't confirm your inquiry. Please try again."
            );
        }

        // Read the permanent PostgreSQL project reference

        const result = await response.json().catch(() => null);

        const projectId = result?.id;

        // Validate the returned UUID

        if (
            typeof projectId !== "string" ||
            !/^[0-9a-f]{8}-(?:[0-9a-f]{4}-){3}[0-9a-f]{12}$/i.test(projectId)
        ) {

            throw new Error(
                "We couldn't verify your reference number. Please retry with the same details."
            );
        }

        // Close the inquiry form

        dialog.close();

        details.reset();

        showTasks([]);

        review.hidden = true;

        // Clear previous conversation

        el("log").replaceChildren();

        // Display successful confirmation

        bubble(
            "Thank you, " + draft.name + "! " +
            "Your renovation inquiry has been saved successfully. " +
            "You can start another project whenever you're ready."
        );

        // Display the actual PostgreSQL project ID

        el("receipt").textContent =
            "Reference: " + projectId;

        // Reset the temporary preview

        previewId = null;

    } catch (error) {

        issue.textContent =
            error.message ||
            "We couldn't confirm your inquiry. Please try again.";

    } finally {

        setSaving(false);
    }
};