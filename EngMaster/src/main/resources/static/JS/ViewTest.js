let testId;
const courseId = localStorage.getItem("courseId");
let currentQuestionIndex = 0;

// Fetch test data from local storage
function getTestData() {
    const testData = localStorage.getItem("Test");
    return testData ? JSON.parse(testData) : null;
}

// Render question buttons dynamically
function renderQuestionButtons(testData) {
    const questionButtons = document.getElementById("questionButtons");
    questionButtons.innerHTML = ""; // Clear existing buttons
    testData.quizz.forEach((quiz, index) => {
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
    currentQuestionIndex = index;
    const questionBody = document.getElementById("questionBody");
    const currentQuestionTitle = document.getElementById("currentQuestionTitle");
    const quiz = testData.quizz[index];

    currentQuestionTitle.textContent = `Question ${index + 1}`;
    questionBody.innerHTML = `
        <p>${quiz.title}</p>
        <form id="questionForm">
            <label>
                <input type="radio" name="answer" value="${quiz.answerA}" ${userAnswers[index] === quiz.answerA ? "checked" : ""}> 
                ${quiz.answerA}
            </label><br>
            <label>
                <input type="radio" name="answer" value="${quiz.answerB}" ${userAnswers[index] === quiz.answerB ? "checked" : ""}> 
                ${quiz.answerB}
            </label><br>
            <label>
                <input type="radio" name="answer" value="${quiz.answerC}" ${userAnswers[index] === quiz.answerC ? "checked" : ""}> 
                ${quiz.answerC}
            </label><br>
            <label>
                <input type="radio" name="answer" value="${quiz.answerD}" ${userAnswers[index] === quiz.answerD ? "checked" : ""}> 
                ${quiz.answerD}
            </label><br>
        </form>
    `;

    // Add event listener to track user selection
    const form = document.getElementById("questionForm");
    form.addEventListener("change", (e) => {
        userAnswers[index] = e.target.value; // Store selected answer
    });
}

// Submit the test
function submitTest() {
    const testData = getTestData();
    if (!testData) {
        alert("Test data is missing!");
        return;
    }

    const submission = {
        testId: testId,
        quizzes: [],
    };
    let correctCount = 0;

    testData.quizz.forEach((quiz, index) => {
        const userAnswer = userAnswers[index] || null; // Fetch stored user answer

        submission.quizzes.push({
            quizId: quiz.id,
            answer: userAnswer,
            isCorrect: userAnswer === quiz.correctAnswer,
        });

        console.log(userAnswer)

        if (userAnswer === quiz.correctAnswer) {
            correctCount++;
            console.log(quiz.correctAnswer);
        }
    });

    console.log(`You got ${correctCount} out of ${testData.quizz.length} correct.`);

    fetch(`/UpdateCourseTestProgress/${courseId}/${testId}/${correctCount}`, {
        method: "PUT",
        headers: {
            "Content-Type": "application/json",
        },
    })
        .then((response) => {
            if (!response.ok) throw new Error(`HTTP error! Status: ${response.status}`);
            return response.text();
        })
        .then(() => {
            localStorage.setItem("CourseId", courseId);
            localStorage.setItem("TestResult", JSON.stringify({
                totalQuestions: testData.quizz.length,
                correctAnswers: correctCount,
                points: (correctCount / testData.quizz.length) * 100,
            }));
            window.location.href = "/MainUI/ViewScore";
        })
        .catch((error) => console.error("Error:", error));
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
    if (testData) {
        testId = testData.id;
        renderQuestionButtons(testData);
        showQuestion(0, testData); // Show the first question
    } else {
        alert("No test data found!");
    }

    startCountdown(15 * 60 + 30); // 15 minutes 30 seconds
};

document.getElementById("submitTest").addEventListener("click", submitTest);

