// Main initialization function
let courseData;  // Course data from server
let progressData;  // Assuming there's only one progress entry for a user-course pair

async function initializePage(courseData, progressData) {
    // Render the page with the provided data
    renderCourseDetails(courseData);
    renderProgress(progressData, courseData);
}

// Render functions
function renderCourseDetails(courseData) {
    // Basic course info
    document.getElementById('courseName').textContent = courseData.courseName;
    document.getElementById('author').textContent = courseData.author;
    document.getElementById('difficulty').textContent = courseData.difficulty;
    document.getElementById('level').textContent = courseData.level;
    document.getElementById('description').textContent = courseData.description;

    // Render sessions
    renderSessions(courseData.session);

    // Render tests
    renderTests(courseData.tests);
}

function renderSessions(sessions) {

    const sessionList = document.getElementById('sessionList');
    sessionList.innerHTML = ''; // Clear existing content

    if (!sessions || sessions.length === 0) {
        sessionList.innerHTML = '<li>No sessions available.</li>';
        return;
    }

    sessions.forEach(session => {
        let completed = false;
        progressData.completedSessionIds.forEach(completedSessionId => {
            // Your logic goes here
            if (session.id === completedSessionId) {
                completed = true
            }
        });


        const li = document.createElement('li');
        li.className = `session-item ${completed ? 'completed' : ''}`;
        li.innerHTML = `
            <span class="session-ordinal">${session.ordinalNumbers || 'N/A'}</span>
            <span class="session-title">${session.sessionName}</span>
        `;
        li.addEventListener('click', () => {
            console.log(`Session clicked: `,session);
            // You can handle any action here, such as redirecting or updating UI
            // handleSessionClick(session.id, session.sessionName);
            localStorage.setItem("Session",JSON.stringify(session));
            localStorage.setItem("courseId",courseData.id);
            window.location.href = "/MainUI/ViewSessionDetail";

        });

        sessionList.appendChild(li);
    });
}

function renderTests(tests) {
    const testList = document.getElementById('testList');
    testList.innerHTML = ''; // Clear existing content

    if (!tests || tests.length === 0) {
        testList.innerHTML = '<li>No tests available.</li>';
        return;
    }

    tests.forEach(test => {
        let completed = false;
        // Ensure progressData and completedTestIds are valid
        if (progressData && progressData.completedTestIds) {
            progressData.completedTestIds.forEach(completedTestId => {
                if (test.id === completedTestId) {
                    completed = true;
                }
            });
        }

        // Safely calculate score, ensuring progressData and currentTest are valid
        let score = '';
        if (progressData && progressData.currentTest && test.quizz && test.quizz.length > 0) {
            const currentScore = progressData.currentTest.currentScore || 0;
            score = (currentScore / test.quizz.length) * 100;
            console.log("Score",currentScore)
        }

        const li = document.createElement('li');
        li.className = `test-item ${completed ? 'completed' : ''}`;
        li.innerHTML = `
            <span class="test-title">${test.testNumber} ${test.testName}</span>
            <span class="test-score">${score ? `Score: ${score.toFixed(2)}%` : ''}</span>
        `;

        li.addEventListener('click', () => {
            console.log(`test clicked:`, test);
            localStorage.setItem("Test", JSON.stringify(test));
            localStorage.setItem("courseId", courseData.id);
            window.location.href = "/MainUI/ViewTest";
        });

        testList.appendChild(li);
    });
}


function renderProgress(progressData, courseData) {
    // Check if progressData is available
    if (!progressData) {
        console.error("Progress data is undefined or null");
        return;
    }

    // Ensure completedSessionIds and completedTestIds are always arrays
    const completedSessionIds = progressData.completedSessionIds || [];
    const completedTestIds = progressData.completedTestIds || [];

    const totalItems = courseData.session.length + courseData.tests.length;
    const completedItems = completedSessionIds.length + completedTestIds.length;
    const progressPercentage = (completedItems / totalItems) * 100;

    // Dates
    document.getElementById('dateStarted').textContent = progressData.dateStarted ?
        formatDate(progressData.dateStarted) : 'Not started yet';
    document.getElementById('lastAccessed').textContent = progressData.lastAccessed ?
        formatDate(progressData.lastAccessed) : 'Not accessed yet';

    if (progressPercentage === 100) {
        document.getElementById('dateCompleted').textContent = "Completed";
    } else {
        document.getElementById('dateCompleted').textContent = progressData.dateCompleted
            ? formatDate(progressData.dateCompleted)
            : 'Not completed';
    }

    // Current activity
    document.getElementById('currentSession').textContent = progressData.currentSession?.sessionName || 'No session in progress';
    document.getElementById('currentTest').textContent = progressData.currentTest?.title || 'No test in progress';

    // Completion stats

    document.getElementById('sessionsCompleted').textContent = `${progressData.completedSessionIds.length}/${courseData.session.length}`;
    document.getElementById('testsCompleted').textContent = `${progressData.completedTestIds.length}/${courseData.tests.length}`;

    // Notes
    document.getElementById('userNotes').value = progressData.notes || '';

    // Progress bar
    updateProgressBar(completedSessionIds, completedTestIds, courseData);
}

function updateProgressBar(completedSessionIds, completedTestIds, courseData) {
    const totalItems = courseData.session.length + courseData.tests.length;
    const completedItems = completedSessionIds.length + completedTestIds.length;
    const progressPercentage = (completedItems / totalItems) * 100;

    const progressBar = document.getElementById('progressBar');
    progressBar.style.width = `${progressPercentage}%`;
    progressBar.setAttribute('aria-valuenow', progressPercentage);
}

// Utility functions
function formatDate(dateString) {
    if (!dateString) return 'N/A';
    return new Date(dateString).toLocaleDateString();
}

// Initialize the page when loaded
document.addEventListener('DOMContentLoaded', () => {
    const courseId = localStorage.getItem("CourseId");  // Get course ID from local storage or other means
    fetch(`/LoadEnrolledCourseData/${courseId}`, {
        method: "GET",
        headers: {
            "Content-Type": "application/json"
        },
    }).then((response) => {
        if (!response.ok) {
            throw new Error(`HTTP error! Status: ${response.status}`);
        }
        return response.json();
    })
        .then((data) => {
            localStorage.clear();
            // Log the received data
            console.log(data);

            courseData = data.course;  // Course data from server
            progressData = data.progress || {};  // Assuming there's only one progress entry for a user-course pair

            // Use the data in your UI
            initializePage(courseData, progressData);
        })
        .catch((error) => console.error("Error:", error));
});
