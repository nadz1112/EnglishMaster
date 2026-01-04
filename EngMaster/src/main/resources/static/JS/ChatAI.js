document.addEventListener("DOMContentLoaded", () => {

    const input = document.querySelector(".input-area input");
    const sendBtn = document.querySelector(".send-btn");
    const messages = document.querySelector(".messages-container");
    const newChatBtn = document.querySelector(".btn-new-chat");

    sendBtn.addEventListener("click", sendMessage);
    input.addEventListener("keypress", e => {
        if (e.key === "Enter") sendMessage();
    });

    function sendMessage() {
        const text = input.value.trim();
        if (!text) return;

        appendUserMessage(text);
        input.value = "";

        fetch("/api/chat", {
            method: "POST",
            headers: {
                "Content-Type": "application/json"
            },
            body: JSON.stringify({ message: text })
        })
        .then(res => res.json())
        .then(data => appendAIMessage(data.reply))
        .catch(() => appendAIMessage("Error connecting to AI."));
    }

    function appendUserMessage(text) {
        messages.innerHTML += `
            <div class="message user">
                <div class="bubble">${escapeHtml(text)}</div>
            </div>
        `;
        scrollBottom();
    }

    function appendAIMessage(text) {
        messages.innerHTML += `
            <div class="message ai">
                <div class="avatar"><i class='bx bx-bot'></i></div>
                <div class="bubble ai-content">
                    ${marked.parse(text)}
                </div>
            </div>
        `;
        scrollBottom();
    }

    newChatBtn.addEventListener("click", () => {
        if (!confirm("Start a new chat? Current conversation will be cleared.")) return;

        // Xoá toàn bộ tin nhắn
        messages.innerHTML = `
            <div class="message ai">
                <div class="avatar"><i class='bx bx-bot'></i></div>
                <div class="bubble">
                    Hello! I'm your AI Tutor. How can I help you with your English today?
                </div>
            </div>
        `;
    });

    function scrollBottom() {
        messages.scrollTop = messages.scrollHeight;
    }

    // tránh XSS
    function escapeHtml(str) {
        return str
            .replace(/&/g, "&amp;")
            .replace(/</g, "&lt;")
            .replace(/>/g, "&gt;");
    }

});
