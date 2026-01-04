document.addEventListener("DOMContentLoaded", () => {
    const courseId = localStorage.getItem("CourseId")
    fetch(`/LoadSelectedCourse/${courseId}`, {
        method: "GET",
        headers: {
            "Content-Type": "application/json"
        },
    })
        .then(response => {
            if (!response.ok) {
                throw new Error(`HTTP error! Status: ${response.status}`);
            }
            return response.json();  // Parse JSON response
        })
        .then(data => {
            console.log("Fetched courses data:", data);
            localStorage.clear();
           // displayCourses(courses); // Display all courses initially
            initializeCoursePage(data);
        })
        .catch(error => console.error('Error fetching data:', error));

});



// Function to initialize the page
function initializeCoursePage(courseDetails) {
    if (!courseDetails.description) {
        courseDetails.description = "Short description of course";
    }

    // Set basic course info
    document.getElementById('courseName').textContent = courseDetails.courseName;
    document.getElementById('author').textContent = courseDetails.author;
    document.getElementById('dateCreated').textContent = new Date(courseDetails.dateCreated).toLocaleDateString();
    document.getElementById('difficulty').textContent = courseDetails.difficulty;
    document.getElementById('level').textContent = courseDetails.level;
    document.getElementById('status').textContent = courseDetails.status ? 'Enrolled' : 'Not yet enroll';
    document.getElementById('description').textContent = courseDetails.description;

    const statusElement = document.getElementById('status');
    const enrollButton = document.getElementById('enrollButton');

    if (courseDetails.status) {
        statusElement.textContent = 'Enrolled';
        enrollButton.style.display = 'none';
    } else {
        statusElement.textContent = 'Not yet enroll';
        enrollButton.style.display = 'block';
    }

    // Add click handler for activate button
    enrollButton.addEventListener('click', function() {
        courseDetails.status = true;
        statusElement.textContent = 'Enrolled';
        enrollButton.style.display = 'none';
        console.log("Enrolled in",courseDetails.id,courseDetails.courseName);
        enrollInCourse(courseDetails.id);

    });
    // Render sessions
    const sessionsList = document.getElementById('sessionsList');
    sessionsList.innerHTML = courseDetails.session.map(session => `
                <div class="session-item" onclick="">
                    <span class="session-number">${session.ordinalNumbers}</span>
                    <span class="session-name">${session.sessionName}</span>
                </div>
            `).join('');

    // Render tests
    const testsList = document.getElementById('testsList');
    testsList.innerHTML = courseDetails.tests.map(test => `
                <div class="test-item">
                    <div class="test-header">
                        <span class="test-name">${test.testName}</span>
                        <span class="test-number">Test ${test.testNumber}</span>
                    </div>
                    <div class="test-details">
                        Number of Questions: ${test.quizz.length}
                    </div>
                </div>
            `).join('');
}

function enrollInCourse(CourseId)
{
    const statusElement = document.getElementById('status');
    const enrollButton = document.getElementById('enrollButton');

    fetch(`/EnrollInCourse/${CourseId}`, {
        method: "POST",
        headers: {
            "Content-Type": "application/json",
        },
    }).then(response =>
    {
       if(response.ok)
       {
           return response.json()
       }
       else
       {

           statusElement.textContent = 'Not yet enroll';
           enrollButton.style.display = 'block';

           throw new Error(`HTTP error! Status: ${response.status}`);
       }
    }).then(data=>
    {
            statusElement.textContent = 'Enrolled';
            enrollButton.style.display = 'none';

            console.log("Enrolled")
    })

}

