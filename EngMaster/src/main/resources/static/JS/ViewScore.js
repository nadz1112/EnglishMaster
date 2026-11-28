

document.addEventListener("DOMContentLoaded", () => {
    const query = new URLSearchParams(window.location.search);
    const courseId = query.get("courseId");
    const testId = query.get("testId");
    const resultKey = courseId && testId ? `TestResult:${courseId}:${testId}` : null;
    function getTestResult() {
        const resultData = resultKey ? sessionStorage.getItem(resultKey) : localStorage.getItem("TestResult");
        return resultData ? JSON.parse(resultData) : null;

    }

    // Function to update the score display dynamically
    function updateScoreCard() {
        const testResult = getTestResult();

        if (testResult) {
            // Destructure the data from local storage
            const { totalQuestions, correctAnswers, points } = testResult;

            // Update the score details in the HTML
            document.querySelector(".total span").textContent = totalQuestions || 0;
            document.querySelector(".correct span").textContent = correctAnswers || 0;
            document.querySelector(".wrong span").textContent = (totalQuestions - correctAnswers) || 0;
            const pointsLabel = document.createElement("strong");
            pointsLabel.textContent = `+${points || 0} points`;
            document.querySelector(".points").replaceChildren("You've scored ", pointsLabel);
        } else {
            console.error("No test result data found in local storage.");
        }
    }

    // Retry button functionality
    document.querySelector(".retry-button").addEventListener("click", () => {
        if (resultKey) sessionStorage.removeItem(resultKey);
        else localStorage.removeItem("TestResult");
        window.location.href = courseId && testId
            ? "/MainUI/ViewTest?" + new URLSearchParams({courseId, testId})
            : "/MainUI/ViewTest";
    });

    // Back button functionality
    document.querySelector(".back-button").addEventListener("click", () => {
        window.location.href = courseId
            ? "/MainUI/ViewEnrolledCourseDetails?" + new URLSearchParams({courseId}) + "#study-tests"
            : "/MainUI";
    });

    // Initialize the score card with data
    updateScoreCard();
});
