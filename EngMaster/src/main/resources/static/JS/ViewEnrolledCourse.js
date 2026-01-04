// Initialize courses as an empty array
let courses = [];
let currentPage = 0; // Track current page
const pageSize = 9; // Number of items per page
let totalPages = 0; // Track total pages

document.addEventListener("DOMContentLoaded", () => {
    loadCourses(currentPage, pageSize); // Fetch courses data for the first page
});

// Function to load courses with pagination
function loadCourses(page = 0, size = pageSize) {
    fetch(`/LoadEnrolledCourse?page=${page}&size=${size}`, {
        method: "GET",
        headers: {
            "Content-Type": "application/json"
        },
    })
        .then(response => {
            if (!response.ok) {
                throw new Error(`HTTP error! Status: ${response.status}`);
            }
            return response.json(); // Parse JSON response
        })
        .then(data => {
            console.log("Fetched courses data:", data);
            courses = data.content || []; // Update courses for the current page
            totalPages = data.totalPages || 0; // Total pages from server response
            currentPage = data.number || 0; // Current page number
            displayCourses(courses); // Display courses for the current page
            renderPagination(); // Render pagination controls
        })
        .catch(error => console.error('Error fetching data:', error));
}

// Function to create a course card
function createCourseCard(course) {
    // Set default values if data is missing
    course.description = course.description || "Short description of course";

    const imageUrl = course.imageAvatar
        ? `data:image/jpeg;base64,${course.imageAvatar}`
        : "https://via.placeholder.com/300x160";

    return `
        <div class="course-card" data-category="${course.level}" data-id="${course.id}" onclick="viewCourseDetails(${course.id})">
            <img src="${imageUrl}" alt="Course image" onerror="this.src='https://via.placeholder.com/300x160'">
            <div class="course-content">
                <h3>${course.courseName || 'No Name'}</h3>
                <p>${course.description}</p>
                <p>Level: ${course.level || 'No Level Specified'}</p>
                <div class="course-meta">
                    <span class="sessions">${course.session ? course.session.length : 0} Session(s)</span>
                    <span class="tests">${course.tests ? course.tests.length : 0} Test(s)</span>
                </div>
                <button class="delete-btn" onclick="event.stopPropagation(); deleteCourse(${course.id})">Quit Course</button>
            </div>
        </div>
    `;
}

// Function to display courses
function displayCourses(courseList) {
    const courseGrid = document.getElementById('courseGrid');
    if (!courseList || courseList.length === 0) {
        courseGrid.innerHTML = '<p>No courses available.</p>';
        return;
    }
    courseGrid.innerHTML = courseList.map(createCourseCard).join('');
}

// Function to render pagination controls
function renderPagination() {
    const paginationContainer = document.getElementById('pagination');
    paginationContainer.innerHTML = ''; // Clear existing pagination controls

    const prevButton = document.createElement('button');
    prevButton.textContent = 'Previous';
    prevButton.disabled = currentPage === 0;
    prevButton.onclick = () => loadCourses(currentPage - 1);
    paginationContainer.appendChild(prevButton);

    for (let i = 0; i < totalPages; i++) {
        const pageButton = document.createElement('button');
        pageButton.textContent = i + 1;
        pageButton.disabled = i === currentPage;
        pageButton.onclick = () => loadCourses(i);
        paginationContainer.appendChild(pageButton);
    }

    const nextButton = document.createElement('button');
    nextButton.textContent = 'Next';
    nextButton.disabled = currentPage === totalPages - 1;
    nextButton.onclick = () => loadCourses(currentPage + 1);
    paginationContainer.appendChild(nextButton);
}

// Search functionality
document.getElementById('searchCourse').addEventListener('input', (e) => {
    const searchTerm = e.target.value.toLowerCase();
    const filteredCourses = courses.filter(course =>
        course.courseName.toLowerCase().includes(searchTerm) ||
        course.description.toLowerCase().includes(searchTerm)
    );
    displayCourses(filteredCourses);
});

// Category filter functionality
document.getElementById('levelFilter').addEventListener('change', (e) => {
    const level = e.target.value;
    const filteredCourses = level
        ? courses.filter(course => course.level === level)
        : courses; // Use all courses if no filter is selected
    displayCourses(filteredCourses);
});

// View course details
function viewCourseDetails(courseId) {
    console.log(`Course chosen ID: ${courseId}`);
    localStorage.setItem("CourseId", courseId);
    window.location.href = "/MainUI/ViewEnrolledCourseDetails";
}

// Delete course functionality (Remove course card from UI)
function deleteCourse(courseId) {
    console.log("Deleting course:", courseId);
    // Find the course card element by its course ID
    const courseCard = document.querySelector(`.course-card[data-id='${courseId}']`);

    if (courseCard) {
        // Remove the course card element from the DOM
        courseCard.remove();

        // Optionally, you can also remove the course from the courses array
        // courses = courses.filter(course => course.id !== courseId);

        // If needed, you can also send an API request to the backend to delete the course.
        // Uncomment the following code if you want to call an API for deletion:
        /*
        fetch(`/DeleteCourse/${courseId}`, {
            method: "DELETE",
            headers: {
                "Content-Type": "application/json",
            },
        })
        .then((response) => {
            if (response.ok) {
                alert("Course deleted successfully!");
            } else {
                alert("Failed to delete the course.");
            }
        })
        .catch(error => console.error('Error deleting course:', error));
        */
    } else {
        alert("Course not found!");
    }
}
