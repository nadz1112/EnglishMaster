let latestLoad = 0;

document.addEventListener("DOMContentLoaded", () => {
    const searchInput = document.getElementById("search-input");
    const topicFilter = document.getElementById("topic-filter");
    const statusFilter = document.getElementById("status-filter");
    const flashcardBtn = document.getElementById("flashcard-btn");

    const flashcardsUrl = new URL(flashcardBtn.href);
    function refreshNotebook() {
        const filters = new URLSearchParams({
            q: searchInput.value.trim(), topic: topicFilter.value, status: statusFilter.value
        });
        flashcardsUrl.search = filters.toString();
        flashcardBtn.href = flashcardsUrl.href;
        loadNotebook();
    }
    searchInput.addEventListener("input", refreshNotebook);
    topicFilter.addEventListener("change", refreshNotebook);
    statusFilter.addEventListener("change", refreshNotebook);

    refreshNotebook();
});

async function loadNotebook() {
    const load = ++latestLoad;
    const q = document.getElementById("search-input").value.trim();
    const topic = document.getElementById("topic-filter").value;
    const status = document.getElementById("status-filter").value;

    const params = new URLSearchParams({ topic, q, status });
    try {
        const res = await fetch(`/MainUI/api/notebook?${params.toString()}`);
        const data = await res.json();
        if (!res.ok || !data.success) throw new Error("Could not load notebook");
        if (load !== latestLoad) return;

        document.getElementById("stat-total").textContent = data.total ?? 0;
        document.getElementById("stat-learning").textContent = data.learningCount ?? 0;
        document.getElementById("stat-mastered").textContent = data.masteredCount ?? 0;

        const items = data.items || [];
        const empty = document.getElementById("notebook-empty");
        empty.hidden = items.length > 0;
        if (!empty.hidden) {
            const hasWords = Number(data.total) > 0;
            document.getElementById("notebook-empty-title").textContent = hasWords
                ? uiText("No matching words", "Không tìm thấy từ phù hợp") : uiText("You have no saved words", "Bạn chưa lưu từ nào");
            document.getElementById("notebook-empty-hint").textContent = hasWords
                ? uiText("Try another search or adjust the filters.", "Thử từ khóa khác hoặc điều chỉnh bộ lọc.")
                : uiText("Recognize objects in photos to add words to your notebook.", "Nhận diện đồ vật trong ảnh để thêm từ mới vào sổ tay.");
            document.getElementById("notebook-detect-link").hidden = hasWords;
        }
        document.getElementById("notebook-status").hidden = true;
        renderNotebook(items);
    } catch {
        if (load === latestLoad) showNotebookError(uiText("Could not load the notebook. Reload the page to try again.", "Không tải được sổ tay. Hãy tải lại trang để thử lại."));
    }
}

function renderNotebook(items) {
    const grid = document.getElementById("notebook-grid");
    const template = document.getElementById("notebook-card-template");
    grid.replaceChildren();

    items.forEach(item => {
        const card = template.content.firstElementChild.cloneNode(true);
        const mastered = Boolean(item.mastered);
        card.classList.toggle("mastered", mastered);
        card.querySelector(".nb-word").textContent = item.word ?? "";
        const partOfSpeech = card.querySelector(".nb-pos");
        partOfSpeech.textContent = item.partOfSpeech ?? "";
        partOfSpeech.hidden = !item.partOfSpeech;
        card.querySelector(".nb-topic").textContent = item.topicLabel || item.topic || uiText("Other", "Khác");
        card.querySelector(".nb-ipa").textContent = item.ipa || "";
        card.querySelector(".nb-meaning").textContent = item.meaningVi || "";
        if (item.exampleEn || item.exampleVi) {
            card.querySelector(".nb-ex-en").textContent = item.exampleEn || "";
            card.querySelector(".nb-ex-vi").textContent = item.exampleVi || "";
        } else {
            card.querySelector(".nb-example").remove();
        }

        card.querySelector(".speak").addEventListener("click", () => speakWord(item.word));
        const toggle = card.querySelector(".toggle");
        toggle.classList.toggle("done", mastered);
        toggle.setAttribute("aria-pressed", String(mastered));
        toggle.textContent = mastered ? uiText("Mastered", "Đã thuộc") : uiText("Mark as mastered", "Đánh dấu thuộc");
        toggle.addEventListener("click", () => toggleWord(item.id, !mastered, toggle));
        card.querySelector(".del").addEventListener("click", () => deleteWord(item.id));
        grid.appendChild(card);
    });
}

async function toggleWord(id, mastered, button) {
    button.disabled = true;
    try {
        await updateNotebook(`/MainUI/api/notebook/${id}/toggle`, {
            method: "PATCH",
            headers: { "Content-Type": "application/json" },
            body: JSON.stringify({ mastered })
        });
    } finally {
        button.disabled = false;
    }
}

async function deleteWord(id) {
    if (!confirm(uiText("Remove this word from the notebook?", "Xóa từ vựng này khỏi sổ tay?"))) return;
    await updateNotebook(`/MainUI/api/notebook/${id}`, { method: "DELETE" });
}

async function updateNotebook(url, options) {
    try {
        const res = await fetch(url, options);
        if (!res.ok) throw new Error("Could not update notebook");
        await loadNotebook();
    } catch {
        showNotebookError(uiText("Could not update the notebook. Try again.", "Không cập nhật được sổ tay. Hãy thử lại."));
    }
}

function showNotebookError(message) {
    const status = document.getElementById("notebook-status");
    status.textContent = message;
    status.hidden = false;
}

function speakWord(text) {
    if (!("speechSynthesis" in window)) return;
    window.speechSynthesis.cancel();
    const utter = new SpeechSynthesisUtterance(text);
    utter.lang = "en-US";
    utter.rate = 0.95;
    window.speechSynthesis.speak(utter);
}
