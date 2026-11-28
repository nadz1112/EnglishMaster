let testId;
const courseId = window.activeCourseId ?? localStorage.getItem("courseId");
let submitting = false;
let currentQuestion = 0;

// Fetch test data from local storage
function getTestData() {
    if (window.activeTest) return window.activeTest;
    const testData = localStorage.getItem("Test");
    if (!testData) {
        return null;
    }
    const data = JSON.parse(testData);
    const questions = [...(data.quizz || [])]
        .sort((first, second) => (first.num ?? Infinity) - (second.num ?? Infinity))
        .map(q => ({id: q.id, title: q.title, choices: [q.answerA, q.answerB, q.answerC, q.answerD]}));
    return {id: data.id, questions};
}

// Render question buttons dynamically
function renderQuestionButtons(testData) {
    const questionButtons = document.getElementById("questionButtons");
    questionButtons.innerHTML = ""; // Clear existing buttons
    testData.questions.forEach((quiz, index) => {
        const button = document.createElement("button");
        button.className = "question-btn";
        button.textContent = index + 1;
        button.addEventListener("click", () => showQuestion(index, testData));
        questionButtons.appendChild(button);
    });
}

// Show a specific question
let userAnswers = {}; // To store the user's answers

function showQuestion(index, testData) {

    const questionBody = document.getElementById("questionBody");
    const currentQuestionTitle = document.getElementById("currentQuestionTitle");
    const quiz = testData.questions[index];
    currentQuestion = index;
    document.getElementById("prevQuestionBtn").disabled = index === 0;
    document.getElementById("nextQuestionBtn").disabled = index === testData.questions.length - 1;

    currentQuestionTitle.textContent = `Question ${index + 1}`;
    const title = document.createElement("p");
    title.textContent = quiz.title;
    const form = document.createElement("form");
    form.id = "questionForm";
    quiz.choices.forEach((answer, option) => {
        const label = document.createElement("label");
        const input = document.createElement("input");
        input.type = "radio";
        input.name = "answer";
        input.value = option;
        input.checked = userAnswers[quiz.id] === option;
        label.append(input, " ", answer || "");
        form.append(label, document.createElement("br"));
    });
    questionBody.replaceChildren(title, form);
    form.addEventListener("change", (e) => {
        userAnswers[quiz.id] = Number(e.target.value);
    });
}

// Submit the test
async function submitTest() {
    if (submitting || !testId || !courseId) {
        return;
    }
    submitting = true;
    const button = document.getElementById("submitTest");
    button.disabled = true;
    try {
        const response = await fetch(`/MainUI/courses/${courseId}/tests/${testId}/submit`, {
            method: "POST",
            headers: {"Content-Type": "application/json"},
            body: JSON.stringify(userAnswers)
        });
        if (!response.ok) throw new Error("Could not grade test");
        const {correct, total} = await response.json();
        sessionStorage.setItem(`TestResult:${courseId}:${testId}`, JSON.stringify({
            totalQuestions: total, correctAnswers: correct, points: (correct / total) * 100
        }));
        window.location.href = "/MainUI/ViewScore?" + new URLSearchParams({courseId, testId});
    } catch {
        alert("Chưa nộp được bài kiểm tra. Hãy thử lại.");
        submitting = false;
        button.disabled = false;
    }
}

// Timer function
function startCountdown(durationInSeconds) {
    let remainingTime = durationInSeconds;
    const intervalId = setInterval(() => {
        const hours = Math.floor(remainingTime / 3600);
        const minutes = Math.floor((remainingTime % 3600) / 60);
        const seconds = remainingTime % 60;

        document.getElementById("timer").textContent = `${String(hours).padStart(2, "0")} : ${String(minutes).padStart(2, "0")} : ${String(seconds).padStart(2, "0")}`;
        if (remainingTime <= 0) {
            clearInterval(intervalId);
            alert("Time's up!");
            submitTest();
        }
        remainingTime--;
    }, 1000);
}

// Initialization
window.onload = function () {
    const testData = getTestData();
    if (testData?.questions.length) {
        testId = testData.id;
        renderQuestionButtons(testData);
        showQuestion(0, testData); // Show the first question
        document.getElementById("prevQuestionBtn").addEventListener("click", () => showQuestion(currentQuestion - 1, testData));
        document.getElementById("nextQuestionBtn").addEventListener("click", () => showQuestion(currentQuestion + 1, testData));
        startCountdown(15 * 60 + 30);
    } else {
        document.getElementById("submitTest").disabled = true;
        document.getElementById("prevQuestionBtn").disabled = true;
        document.getElementById("nextQuestionBtn").disabled = true;
        document.getElementById("questionBody").textContent = "No questions are available for this test.";
    }
};

document.getElementById("submitTest").addEventListener("click", submitTest);

