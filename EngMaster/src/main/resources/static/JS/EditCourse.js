let courseData = {};

// Initialize the page


function loadCourseData(data) {
    // Load basic course information
    console.log("Loading course data into UI:", data);
    document.getElementById('courseName').value = data.courseName || '';
    document.getElementById('difficulty').value = data.difficulty || '';
    document.getElementById('level').value = data.level || '';
    document.getElementById('courseDes').value = data.description || '';
    // You might want to display these additional fields
    // Add these fields to your HTML if needed

}


function addSession() {
document.getElementById("AddSessionForm").style.display="block";
document.getElementById("CourseDetails").style.display="none";
    document.getElementById("AddSessionDetails").addEventListener("click",function (event){
        event.preventDefault()
        const sessionData = {
            id: "",
            sessionName: document.getElementById("SessionName").value,
            ordinalNumbers: parseInt(document.getElementById("OrdinalNumbers").value),  // make sure this is an integer
            description: document.getElementById("sessionDes").value
        };


        console.log("Sending data:", JSON.stringify(sessionData));
        fetch("/AddSession", {
            method: "POST",
            headers: {
                "Content-Type": "application/json"
            },
            body: JSON.stringify(sessionData)
        }).then(response => {
            console.log(response);
            return response.json();  // Parse JSON response
        }).then(data => {

            console.log("Hello but in add session fetch data: ")
            console.log(data)

            if (data["redirectUrl"] === "/AddSessionDetails") {

                console.log("Hello in add session but The data is true");

                document.getElementById("AddSessionForm").style.display="none";
                document.getElementById("CourseDetails").style.display="block";


                sessionData.id =  data["Session_id"];
                courseData.session.push(sessionData);
                updateSidebarList(courseData);
                window.location.href = "/MainUI/AddSessionDetails";
            }

        })
            .catch(error => console.error('Error fetching data:', error));
    });


}

function addTest() {
    document.getElementById("AddTestForm").style.display="block";
    document.getElementById("CourseDetails").style.display="none";
    document.getElementById("AddTestDetails").addEventListener("click",function (event){
        event.preventDefault()
        const testData = {
            id: "",
            testName: document.getElementById("TestName").value,
            testNumber: parseInt(document.getElementById("TestNumber").value),  // make sure this is an integer

        };


        console.log("Sending data:", JSON.stringify(testData));
        fetch("/AddTest", {
            method: "POST",
            headers: {
                "Content-Type": "application/json"
            },
            body: JSON.stringify(testData)
        }).then(response => {
            console.log(response);
            return response.json();  // Parse JSON response
        }).then(data => {

            console.log("Hello but in add test fetch data: ")
            console.log(data)


            if (data["redirectUrl"] === "/AddTestDetails") {

                console.log("Hello in add test but The data is true");

                document.getElementById("AddTestForm").style.display="none";
                document.getElementById("CourseDetails").style.display="block";

                window.location.href = "/MainUI/AddTestDetails";
                testData.id =  data["Test_id"];
                courseData.tests.push(testData);
                updateSidebarList(courseData);

            }

        })
            .catch(error => console.error('Error fetching data:', error));
    });


}
function deleteSession(sessionId) {

    fetch(`/Delsession/${sessionId}`, {
        method: "DELETE",
        headers: {
            "Content-Type": "application/json"
        },
    }).then(response => {
        console.log("Response in del session")
        console.log(response);
        return response.json();  // Parse JSON response
    }).then(data => {

        console.log("Hello but in delete session fetch data: ")
        console.log(data)
        if (data["Response"] === "True") {

            courseData.session = courseData.session.filter(session => session.id !== parseInt(sessionId));
            updateSidebarList(courseData);
        }


    });


}

function deleteTest(testId) {

    fetch(`/Deltest/${testId}`, {
        method: "DELETE",
        headers: {
            "Content-Type": "application/json"
        },
    }).then(response => {
        console.log("Response in del test")
        console.log(response);
        return response.json();  // Parse JSON response
    }).then(data => {

        console.log("Hello but in delete test fetch data: ")
        console.log(data)
        if (data["Response"] === "True") {

            courseData.tests = courseData.tests.filter(test => test.id !== parseInt(testId));
            updateSidebarList(courseData);
        }


    });


}

function openSessionDetails(sessionId, sessionName) {
    // Log the clicked session details

    console.log(`Clicked session: ID=${sessionId}, Name=${sessionName}`);
    fetch(`/OpenEditSessionDetail/${sessionId}`, {
        method: "GET",
        headers: {
            "Content-Type": "application/json",
        },
    })
        .then((response) => {
            if (!response.ok) {
                throw new Error(`HTTP error! Status: ${response.status}`);
            }
            return response.json(); // Parse the JSON response
        })
        .then((data) => {
            console.log("Retrieved Session Data: ");
            console.log(data);

            // Store the session data in localStorage
            localStorage.setItem("sessionMode", "edit");
            localStorage.setItem("sessionData", JSON.stringify(data));

            // Redirect to the new page

            window.location.href = "/MainUI/AddSessionDetails";

        })
        .catch((error) => console.error("Error fetching data:", error));

}

function openTestDetails(testId, testName) {
    // Log the clicked session details

    console.log(`Clicked test: ID=${testId}, Name=${testName}`);
    fetch(`/OpenEditTestDetail/${testId}`, {
        method: "GET",
        headers: {
            "Content-Type": "application/json",
        },
    })
        .then((response) => {
            if (!response.ok) {
                throw new Error(`HTTP error! Status: ${response.status}`);
            }
            return response.json(); // Parse the JSON response
        })
        .then((data) => {
            console.log("Retrieved test Data: ");
            console.log(data);

            // Store the session data in localStorage
            localStorage.setItem("testMode", "edit");
            localStorage.setItem("testData", JSON.stringify(data));

            // Redirect to the new page

            window.location.href = "/MainUI/AddTestDetails";

        })
        .catch((error) => console.error("Error fetching data:", error));
}

function updateSidebarList(courseData) {
    // Update Sessions List
    const sessionsList = document.getElementById('sessionsList');
    const sessionsCount = document.getElementById('sessionsCount');

    sessionsList.innerHTML = '';

    if (!courseData.session || courseData.session.length === 0) {
        sessionsList.innerHTML = `
            <li class="empty-state">
                <i class="fas fa-book-open"></i>
                <p>No sessions added yet</p>
            </li>`;
    } else {
        courseData.session.forEach((session, index) => {
            const li = document.createElement('li');
            li.className = 'list-group-item d-flex justify-content-between align-items-center';
            li.innerHTML = `
                <div id="SessionItems" onclick="openSessionDetails(${session.id}, '${session.sessionName}')">
                    <i class="fas fa-book-reader"></i>
                    <span class="session-number">${session.ordinalNumbers}.</span>
                    <span>${session.sessionName}</span>
                </div>
               <div class="btn-group">
                <button class="btn btn-sm btn-outline-danger" onclick="deleteSession(${session.id})">
                    <i class="fas fa-trash"></i>
                </button>
                <button class="btn btn-sm btn-outline-primary edit-session-btn">                    
                    <i class="fas fa-edit"></i>
                </button>
                </div>
            `;
          //  document.getElementById("editSessionBtt").addEventListener("click",()=>editSession(session));
            sessionsList.appendChild(li);
            li.querySelector(".edit-session-btn").addEventListener("click", () => editSession(session));

        });
    }
    sessionsCount.textContent = `${courseData.session ? courseData.session.length : 0} session${courseData.session && courseData.session.length !== 1 ? 's' : ''}`;

    // Update Tests List
    const testsList = document.getElementById('testsList');
    const testsCount = document.getElementById('testsCount');

    testsList.innerHTML = '';

    if (!courseData.tests || courseData.tests.length === 0) {
        testsList.innerHTML = `
            <li class="empty-state">
                <i class="fas fa-clipboard-list"></i>
                <p>No tests added yet</p>
            </li>`;
    } else {
        courseData.tests.forEach((test, index) => {
            const li = document.createElement('li');
            li.className = 'list-group-item d-flex justify-content-between align-items-center';
            li.innerHTML = `
            // dòng này ban ầu là test.sessionName
                <div onclick="openTestDetails(${test.id}, '${test.testName}')">
                    <i class="fas fa-clipboard-list"></i>
                    <span class="test-number">${test.testNumber}.</span>
                    <span>${test.testName}</span>
                </div>
               <div class="btn-group">
                <button class="btn btn-sm btn-outline-danger" onclick="deleteTest(${test.id})">
                    <i class="fas fa-trash"></i>
                </button>
                <button class="btn btn-sm btn-outline-primary edit-test-btn">
                    <i class="fas fa-edit"></i>
                </button>
             </div>
            `;
           // document.getElementById("editTestBtt").addEventListener("click",()=>editTest(test));
            testsList.appendChild(li);
            li.querySelector(".edit-test-btn").addEventListener("click", () => editTest(test));

        });
    }
    testsCount.textContent = `${courseData.tests ? courseData.tests.length : 0} test${courseData.tests && courseData.tests.length !== 1 ? 's' : ''}`;
}

// Save function

document.getElementById('SaveCourseBtt').addEventListener('click', (event) => {
    event.preventDefault(); // Prevent form submission
    saveCourseData();
});
function saveCourseData() {
    // Gather all form data
    const updatedCourseData = {
        ...courseData,
        courseName: document.getElementById('courseName').value,
        difficulty: document.getElementById('difficulty').value,
        level: document.getElementById('level').value,
    };

    console.log("Updated course data");
    console.log(updatedCourseData)
    // Send to server
    fetch(`/UpdateCourse`, {
        method: 'PUT',
        headers: {
            'Content-Type': 'application/json',
        },
        body: JSON.stringify(updatedCourseData)
    })     .then((response) => {
        if (response.ok) {
            return response.json();
        }
    })
        .then((updatedCourse) => {
            console.log("Updated Course Received from Server:", updatedCourse);

            courseData = updatedCourse;

            console.log("new courseData: ",courseData)

            loadCourseData(updatedCourse);
            updateSidebarList(updatedCourse)

        })
        .catch((error) => console.error("Error updating course:", error));
}


document.addEventListener("DOMContentLoaded", () => {
    // Retrieve the course data from localStorage
    const storedCourseData = localStorage.getItem("courseData");
    const courseStatus = localStorage.getItem("courseStatus")

    if (courseStatus ==="First load" ) {
        courseData = JSON.parse(storedCourseData);
        console.log("Pass in course data form manage course")
        console.log(courseData);
        loadCourseData(courseData);
        updateSidebarList(courseData);
        localStorage.removeItem("courseStatus");
    }
});

function editSession(session) {
    // Log the session to be edited
    console.log("Editing session:", session);

    document.getElementById("AddSessionDetails").style.display = "none";
    document.getElementById("EditSessionBtt").style.display = "block";

    // Populate form fields with session data
    document.getElementById("SessionName").value = session.sessionName;
    document.getElementById("OrdinalNumbers").value = session.ordinalNumbers;
    document.getElementById("sessionDes").value = session.description;

    // Show the session edit form
    document.getElementById("AddSessionForm").style.display = "block";
    document.getElementById("CourseDetails").style.display = "none";

    // Remove any previous event listener
    const saveButton = document.getElementById("EditSessionBtt");
    const newSaveButton = saveButton.cloneNode(true);
    saveButton.parentNode.replaceChild(newSaveButton, saveButton);

    // Attach a new click listener for saving the edits
    newSaveButton.addEventListener("click", function (event) {
        event.preventDefault();

        // Update session details
        const updatedSession = {
            ...session, // Keep other properties intact
            sessionName: document.getElementById("SessionName").value,
            ordinalNumbers: parseInt(document.getElementById("OrdinalNumbers").value),
            description: document.getElementById("sessionDes").value,
        };

        console.log("Updated session data:", JSON.stringify(updatedSession));

        fetch(`/EditSession`, {
            method: "PUT",
            headers: {
                "Content-Type": "application/json",
            },
            body: JSON.stringify(updatedSession),
        })
            .then((response) => {
                console.log("Response in edit session");
                return response.json();
            })
            .then((data) => {
                console.log("Edit session response data:", data);

                // Update courseData locally
                const index = courseData.session.findIndex((s) => s.id === session.id);
                if (index !== -1) {
                    courseData.session[index] = updatedSession;
                }

                // Update UI
                updateSidebarList(courseData);
                document.getElementById("AddSessionForm").style.display = "none";
                document.getElementById("CourseDetails").style.display = "block";
                document.getElementById("AddSessionDetails").style.display = "block";
                document.getElementById("EditSessionBtt").style.display = "none";
            })
            .catch((error) => console.error("Error editing session:", error));
    });
}

function editTest(test) {
    // Log the test to be edited
    console.log("Editing test:", test);

    document.getElementById("AddTestDetails").style.display = "none";
    document.getElementById("EditTestBtt").style.display = "block";

    // Populate form fields with test data
    document.getElementById("TestName").value = test.testName;
    document.getElementById("TestNumber").value = test.testNumber;

    // Show the test edit form
    document.getElementById("AddTestForm").style.display = "block";
    document.getElementById("CourseDetails").style.display = "none";

    // Remove any previous event listener
    const saveButton = document.getElementById("EditTestBtt");
    const newSaveButton = saveButton.cloneNode(true);
    saveButton.parentNode.replaceChild(newSaveButton, saveButton);

    // Attach a new click listener for saving the edits
    newSaveButton.addEventListener("click", function (event) {
        event.preventDefault();

        // Update test details
        const updatedTest = {
            ...test, // Keep other properties intact
            testName: document.getElementById("TestName").value,
            testNumber: parseInt(document.getElementById("TestNumber").value),
        };

        console.log("Updated test data:", JSON.stringify(updatedTest));

        fetch(`/EditTest`, {
            method: "PUT",
            headers: {
                "Content-Type": "application/json",
            },
            body: JSON.stringify(updatedTest),
        })
            .then((response) => {
                console.log("Response in edit test");
                return response.json();
            })
            .then((data) => {
                console.log("Edit test response data:", data);

                // Update courseData locally
                const index = courseData.tests.findIndex((t) => t.id === test.id);
                if (index !== -1) {
                    courseData.tests[index] = updatedTest;
                }

                // Update UI
                updateSidebarList(courseData);
                document.getElementById("AddTestForm").style.display = "none";
                document.getElementById("CourseDetails").style.display = "block";
                document.getElementById("AddTestDetails").style.display = "block";
                document.getElementById("EditTestBtt").style.display = "none";
            })
            .catch((error) => console.error("Error editing test:", error));
    });
}
