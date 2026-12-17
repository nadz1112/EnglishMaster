const query = new URLSearchParams(window.location.search);
const courseId = query.get("courseId");
const testId = query.get("testId");
const resultKey = courseId && testId ? `TestResult:${courseId}:${testId}` : null;

const backLink = document.getElementById("backToCourse");
const retryLink = document.getElementById("retryTest");

if (courseId) {
    backLink.search = new URLSearchParams({courseId});
    backLink.pathname = backLink.pathname.replace(/\/MainUI\/?$/, "/MainUI/ViewEnrolledCourseDetails");
    backLink.hash = "study-tests";
    document.getElementById("backLabel").textContent = uiText("Back to course", "Về khóa học");
}

if (resultKey) retryLink.search = new URLSearchParams({courseId, testId});

retryLink.addEventListener("click", event => {
    if (event.ctrlKey || event.metaKey || event.shiftKey || event.altKey) return;
    try {
        if (resultKey) sessionStorage.removeItem(resultKey);
        else localStorage.removeItem("TestResult");
    } catch {
        // The link can still open the test if browser storage is unavailable.
    }
});

function getTestResult() {
    try {
        const stored = resultKey ? sessionStorage.getItem(resultKey) : localStorage.getItem("TestResult");
        return JSON.parse(stored);
    } catch {
        return null;
    }
}

const result = getTestResult();
if (result) {
    const total = result.totalQuestions;
    const correct = result.correctAnswers;
    if (Number.isInteger(total) && total >= 0 && Number.isInteger(correct) && correct >= 0 && correct <= total) {
        const points = Number.isFinite(result.points) && result.points >= 0 && result.points <= 100
            ? result.points
            : (total ? (correct / total) * 100 : 0);
        document.getElementById("scorePoints").textContent = new Intl.NumberFormat(document.documentElement.lang, {
            maximumFractionDigits: 1
        }).format(points);
        document.getElementById("scoreRing").style.setProperty("--score-fill", `${points}%`);
        document.getElementById("totalQuestions").textContent = total;
        document.getElementById("correctAnswers").textContent = correct;
        document.getElementById("incorrectAnswers").textContent = total - correct;
        document.getElementById("retryLabel").textContent = uiText("Retake test", "Làm lại bài");
        document.getElementById("resultEmpty").hidden = true;
        document.getElementById("resultSummary").hidden = false;
    }
}
