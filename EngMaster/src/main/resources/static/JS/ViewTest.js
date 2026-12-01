const courseId = window.activeCourseId ?? localStorage.getItem("courseId");
const testData = getTestData();
const questions = testData?.questions ?? [];
const userAnswers = {};
let currentQuestion = 0;
let submitting = false;
let expired = false;

const questionBody = document.getElementById("questionBody");
const questionTitle = document.getElementById("currentQuestionTitle");
const questionButtons = document.getElementById("questionButtons");
const prevButton = document.getElementById("prevQuestionBtn");
const nextButton = document.getElementById("nextQuestionBtn");
const submitButton = document.getElementById("submitTest");
const submitLabel = document.getElementById("submitLabel");
const submitDialog = document.getElementById("submitDialog");
const submissionMessage = document.getElementById("submissionMessage");
const progress = document.getElementById("testProgress");
const progressText = document.getElementById("progressText");

function getTestData() {
    if (window.activeTest) return window.activeTest;
    try {
        const data = JSON.parse(localStorage.getItem("Test"));
        if (!data) return null;
        const questions = [...(data.quizz || [])]
            .sort((first, second) => (first.num ?? Infinity) - (second.num ?? Infinity))
            .map(q => ({id: q.id, title: q.title, choices: [q.answerA, q.answerB, q.answerC, q.answerD]}));
        return {id: data.id, name: data.testName ?? data.name, questions};
    } catch {
        return null;
    }
}

function updateProgress() {
    const answeredCount = Object.keys(userAnswers).length;
    progress.value = answeredCount;
    progressText.textContent = `${answeredCount}/${questions.length} câu đã trả lời`;
    questions.forEach((question, index) => {
        const button = questionButtons.children[index];
        const answered = Object.hasOwn(userAnswers, question.id);
        button.classList.toggle("is-answered", answered);
        if (currentQuestion === index) {
            button.setAttribute("aria-current", "step");
        } else {
            button.removeAttribute("aria-current");
        }
        button.setAttribute("aria-label", `Câu ${index + 1}, ${answered ? "đã trả lời" : "chưa trả lời"}`);
    });
}

function showQuestion(index, moveFocus = false) {
    const question = questions[index];
    if (!question) return;

    currentQuestion = index;
    prevButton.disabled = index === 0;
    nextButton.disabled = index === questions.length - 1;
    const total = document.createElement("span");
    total.textContent = ` / ${questions.length}`;
    questionTitle.replaceChildren(`Câu ${index + 1}`, total);

    const prompt = document.createElement("h3");
    prompt.id = "questionPrompt";
    prompt.className = "question-prompt";
    prompt.tabIndex = -1;
    prompt.textContent = question.title;

    const options = document.createElement("div");
    options.className = "answer-list";
    options.setAttribute("role", "radiogroup");
    options.setAttribute("aria-labelledby", prompt.id);
    question.choices.forEach((answer, index) => {
        const label = document.createElement("label");
        label.className = "answer-option";

        const letter = document.createElement("span");
        letter.className = "answer-letter";
        letter.textContent = String.fromCharCode(65 + index);

        const text = document.createElement("span");
        text.className = "answer-text";
        text.textContent = answer ?? "";

        const input = document.createElement("input");
        input.type = "radio";
        input.name = "answer";
        input.value = index;
        input.checked = userAnswers[question.id] === index;
        input.disabled = submitting || expired;
        label.append(letter, text, input);
        options.append(label);
    });
    options.addEventListener("change", event => {
        userAnswers[question.id] = Number(event.target.value);
        updateProgress();
    });
    questionBody.replaceChildren(prompt, options);
    updateProgress();
    if (moveFocus) prompt.focus();
}

function setSubmitting(value) {
    submitting = value;
    submitButton.disabled = value;
    submitLabel.textContent = value ? "Đang nộp bài…" : "Nộp bài";
    questionBody.querySelectorAll("input").forEach(input => {
        input.disabled = value || expired;
    });
}

function showSubmissionMessage(message) {
    submissionMessage.textContent = message;
    submissionMessage.hidden = !message;
}

async function submitTest() {
    if (submitting || !testData?.id || !courseId) return;

    setSubmitting(true);
    showSubmissionMessage(expired ? "Đã hết thời gian làm bài." : "");
    try {
        const response = await fetch(`/MainUI/courses/${courseId}/tests/${testData.id}/submit`, {
            method: "POST",
            headers: {"Content-Type": "application/json"},
            body: JSON.stringify(userAnswers)
        });
        if (!response.ok) throw new Error("Could not grade test");
        const {correct, total} = await response.json();
        sessionStorage.setItem(`TestResult:${courseId}:${testData.id}`, JSON.stringify({
            totalQuestions: total, correctAnswers: correct, points: (correct / total) * 100
        }));
        window.location.href = "/MainUI/ViewScore?" + new URLSearchParams({courseId, testId: testData.id});
    } catch {
        showSubmissionMessage(expired
            ? "Đã hết thời gian. Chưa nộp được bài kiểm tra. Hãy thử lại."
            : "Chưa nộp được bài kiểm tra. Hãy thử lại.");
        setSubmitting(false);
    }
}

function startCountdown(durationInSeconds) {
    const timer = document.getElementById("timer");
    const deadline = Date.now() + durationInSeconds * 1000;
    const intervalId = setInterval(updateTimer, 1000);
    updateTimer();

    function updateTimer() {
        const remaining = Math.max(0, Math.ceil((deadline - Date.now()) / 1000));
        const minutes = Math.floor(remaining / 60);
        const seconds = remaining % 60;
        timer.textContent = [minutes, seconds].map(part => String(part).padStart(2, "0")).join(":");
        timer.closest(".test-timer").classList.toggle("is-urgent", remaining <= 60);
        if (remaining === 0) {
            clearInterval(intervalId);
            expired = true;
            if (submitDialog.open) submitDialog.close();
            submitTest();
        }
    }
}

if (testData?.name) document.getElementById("testName").textContent = testData.name;

if (questions.length) {
    document.getElementById("questionType").hidden = false;
    progress.max = questions.length;
    questions.forEach((question, index) => {
        const button = document.createElement("button");
        button.type = "button";
        button.className = "question-btn";
        button.textContent = index + 1;
        button.addEventListener("click", () => showQuestion(index, true));
        questionButtons.append(button);
    });
    prevButton.addEventListener("click", () => showQuestion(currentQuestion - 1, true));
    nextButton.addEventListener("click", () => showQuestion(currentQuestion + 1, true));
    showQuestion(0);
    if (testData.id && courseId) {
        submitButton.disabled = false;
        startCountdown(15 * 60 + 30);
    }
} else {
    questionButtons.closest("nav").hidden = true;
}

submitButton.addEventListener("click", () => {
    if (expired) {
        submitTest();
        return;
    }
    const remaining = questions.length - Object.keys(userAnswers).length;
    document.getElementById("submitSummary").textContent = remaining
        ? `Bạn còn ${remaining} câu chưa trả lời. Bạn có muốn nộp bài ngay không?`
        : "Bạn đã trả lời tất cả các câu hỏi. Sau khi nộp, bạn sẽ được chuyển đến trang kết quả.";
    submitDialog.showModal();
});

submitDialog.addEventListener("submit", event => {
    event.preventDefault();
    submitDialog.close();
    if (event.submitter?.value === "confirm") submitTest();
});
