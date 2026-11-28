let currentItems = [];

document.addEventListener("DOMContentLoaded", () => {
    const searchInput = document.getElementById("search-input");
    const topicFilter = document.getElementById("topic-filter");
    const statusFilter = document.getElementById("status-filter");
    const flashcardBtn = document.getElementById("flashcard-btn");

    searchInput.addEventListener("input", loadNotebook);
    topicFilter.addEventListener("change", loadNotebook);
    statusFilter.addEventListener("change", loadNotebook);

    flashcardBtn.addEventListener("click", () => {
        if (!currentItems.length) {
            alert("Sổ tay chưa có từ vựng nào để ôn tập Flashcard!");
            return;
        }
        const payload = currentItems.map(item => ({
            vocabulary: item.word,
            meaning: `${item.meaningVi}${item.ipa && item.ipa !== "N/A" ? " (" + item.ipa + ")" : ""}`
        }));
        localStorage.setItem("Vocab", JSON.stringify(payload));
        window.location.href = "/MainUI/FlashCard";
    });

    loadNotebook();
});

async function loadNotebook() {
    const q = document.getElementById("search-input").value.trim();
    const topic = document.getElementById("topic-filter").value;
    const status = document.getElementById("status-filter").value;

    const params = new URLSearchParams({ topic, q, status });
    try {
        const res = await fetch(`/MainUI/api/notebook?${params.toString()}`);
        const data = await res.json();
        if (!data.success) return;

        document.getElementById("stat-total").textContent = data.total ?? 0;
        document.getElementById("stat-learning").textContent = data.learningCount ?? 0;
        document.getElementById("stat-mastered").textContent = data.masteredCount ?? 0;

        currentItems = data.items || [];
        renderNotebook(currentItems);
    } catch (e) {
        console.error("Failed to load notebook:", e);
    }
}

function renderNotebook(items) {
    const grid = document.getElementById("notebook-grid");
    grid.innerHTML = "";

    if (!items.length) {
        grid.innerHTML = `
            <div class="empty-state">
                Chưa có từ vựng nào phù hợp. Hãy vào mục <strong>Nhận diện ảnh AI</strong> để quét đồ vật và lưu từ mới!
            </div>`;
        return;
    }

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
            <div class="nb-example">
                <div><em>"${escapeHtml(item.exampleEn || "")}"</em></div>
                <div class="nb-ex-vi">${escapeHtml(item.exampleVi || "")}</div>
            </div>
            <div class="nb-actions">
                <button type="button" class="nb-btn speak">Nghe</button>
                <button type="button" class="nb-btn toggle ${item.mastered ? "done" : ""}">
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
    const res = await fetch(`/MainUI/api/notebook/${id}/toggle`, { method: "PATCH" });
    if (res.ok) loadNotebook();
}

async function deleteWord(id) {
    if (!confirm("Xóa từ vựng này khỏi sổ tay?")) return;
    const res = await fetch(`/MainUI/api/notebook/${id}`, { method: "DELETE" });
    if (res.ok) loadNotebook();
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
