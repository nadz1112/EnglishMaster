let currentItems = [];
let latestLoad = 0;

document.addEventListener("DOMContentLoaded", () => {
    const searchInput = document.getElementById("search-input");
    const topicFilter = document.getElementById("topic-filter");
    const statusFilter = document.getElementById("status-filter");
    const flashcardBtn = document.getElementById("flashcard-btn");

    searchInput.addEventListener("input", loadNotebook);
    topicFilter.addEventListener("change", loadNotebook);
    statusFilter.addEventListener("change", loadNotebook);

    flashcardBtn.addEventListener("click", () => {
        if (!currentItems.length) return;
        const filters = new URLSearchParams({
            q: searchInput.value.trim(), topic: topicFilter.value, status: statusFilter.value
        });
        window.location.href = flashcardBtn.dataset.url + "?" + filters;
    });

    loadNotebook();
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

        currentItems = data.items || [];
        document.getElementById("flashcard-btn").disabled = !currentItems.length;
        const empty = document.getElementById("notebook-empty");
        empty.hidden = currentItems.length > 0;
        if (!empty.hidden) {
            const hasWords = Number(data.total) > 0;
            document.getElementById("notebook-empty-title").textContent = hasWords
                ? "Không tìm thấy từ phù hợp" : "Bạn chưa lưu từ nào";
            document.getElementById("notebook-empty-hint").textContent = hasWords
                ? "Thử từ khóa khác hoặc điều chỉnh bộ lọc."
                : "Nhận diện đồ vật trong ảnh để thêm từ mới vào sổ tay.";
            document.getElementById("notebook-detect-link").hidden = hasWords;
        }
        document.getElementById("notebook-status").hidden = true;
        renderNotebook(currentItems);
    } catch {
        if (load === latestLoad) showNotebookError("Không tải được sổ tay. Hãy tải lại trang để thử lại.");
    }
}

function renderNotebook(items) {
    const grid = document.getElementById("notebook-grid");
    grid.innerHTML = "";

    items.forEach(item => {
        const card = document.createElement("div");
        card.className = `nb-card ${item.mastered ? "mastered" : ""}`;
        card.innerHTML = `
            <div class="nb-top">
                <div>
                    <span class="nb-word">${escapeHtml(item.word)}</span>
                    <span class="nb-pos">${escapeHtml(item.partOfSpeech || "noun")}</span>
                </div>
                <span class="nb-topic">${escapeHtml(item.topicLabel || item.topic || "Khác")}</span>
            </div>
            <div class="nb-ipa">${escapeHtml(item.ipa || "")}</div>
            <div class="nb-meaning">${escapeHtml(item.meaningVi || "")}</div>
            ${item.exampleEn || item.exampleVi ? `<div class="nb-example">
                <div><em>${escapeHtml(item.exampleEn || "")}</em></div>
                <div class="nb-ex-vi">${escapeHtml(item.exampleVi || "")}</div>
            </div>` : ""}
            <div class="nb-actions">
                <button type="button" class="nb-btn speak"><i class="fa-solid fa-volume-high" aria-hidden="true"></i> Nghe</button>
                <button type="button" class="nb-btn toggle ${item.mastered ? "done" : ""}" aria-pressed="${Boolean(item.mastered)}">
                    ${item.mastered ? "Đã thuộc" : "Đánh dấu thuộc"}
                </button>
                <button type="button" class="nb-btn del" title="Xóa">Xóa</button>
            </div>
        `;

        card.querySelector(".speak").addEventListener("click", () => speakWord(item.word));
        card.querySelector(".toggle").addEventListener("click", () => toggleWord(item.id));
        card.querySelector(".del").addEventListener("click", () => deleteWord(item.id));
        grid.appendChild(card);
    });
}

async function toggleWord(id) {
    await updateNotebook(`/MainUI/api/notebook/${id}/toggle`, "PATCH");
}

async function deleteWord(id) {
    if (!confirm("Xóa từ vựng này khỏi sổ tay?")) return;
    await updateNotebook(`/MainUI/api/notebook/${id}`, "DELETE");
}

async function updateNotebook(url, method) {
    try {
        const res = await fetch(url, { method });
        if (!res.ok) throw new Error("Could not update notebook");
        await loadNotebook();
    } catch {
        showNotebookError("Không cập nhật được sổ tay. Hãy thử lại.");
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

function escapeHtml(str) {
    return String(str)
        .replace(/&/g, "&amp;")
        .replace(/</g, "&lt;")
        .replace(/>/g, "&gt;")
        .replace(/"/g, "&quot;");
}
