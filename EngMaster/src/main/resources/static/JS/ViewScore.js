

document.addEventListener("DOMContentLoaded", () => {
    // Function to retrieve test result data from local storage
    function getTestResult() {
        const resultData = localStorage.getItem("TestResult");
        console.log(resultData);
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
            document.querySelector(".points").innerHTML = `You've scored <strong>+${points || 0} points</strong>`;
        } else {
            console.error("No test result data found in local storage.");
        }
    }

    // Retry button functionality
    document.querySelector(".retry-button").addEventListener("click", () => {
        // Optionally reset the test data and redirect to the test page
        localStorage.removeItem("TestResult");
        window.location.href = "/MainUI/ViewTest";
    });

    // Back button functionality
    document.querySelector(".back-button").addEventListener("click", () => {
        window.location.href = "/MainUI";
    });

    // Initialize the score card with data
    updateScoreCard();
});
