// Initialize courses as an empty array
let courses = [];
let totalPages = 0; // Keep track of total pages
let currentPage = 0; // Current page number (0-indexed)
const pageSize = 9; // Number of items per page

// Fetch courses data with pagination
document.addEventListener("DOMContentLoaded", () => {
    loadCourses(0, pageSize); // Fetch the first page of courses on page load
});

// Function to load courses with pagination
function loadCourses(page = 0, size = pageSize) {
    fetch(`/LoadAllCourse?page=${page}&size=${size}`, {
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
            courses = data.content; // Get courses for the current page
            totalPages = data.totalPages; // Get total number of pages
            currentPage = data.number; // Update current page number

            displayCourses(courses); // Display courses for the current page
            renderPagination(); // Render pagination controls
        })
        .catch(error => console.error('Error fetching data:', error));
}

// Function to create a course card
function createCourseCard(course) {
    // Use placeholder if no description is provided
    if (!course.description) {
        course.description = "Short description of course";
    }

    // Check if the course has an image; otherwise, use a placeholder
    console.log(course)

    let imageUrl = course.imageAvatar

        ? `data:image/jpeg;base64,${course.imageAvatar}` // Ensure proper Base64 prefix
        : "https://via.placeholder.com/300x160";

    return `
        <div class="course-card" data-category="${course.level}" onclick="viewCourseDetails(${course.id})">
            <img src="${imageUrl}" alt="Course image">
            <div class="course-content">
                <h3>${course.courseName || 'No Name'}</h3>
                <p>${course.description}</p>
                <p>Level: ${course.level || 'No Level Specified'}</p>
                <div class="course-meta">
                    <span class="sessions">${course.session ? course.session.length : 0} Session(s)</span>
                    <span class="tests">${course.tests ? course.tests.length : 0} Test(s)</span>
                </div>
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
    paginationContainer.innerHTML = ''; // Clear current pagination controls

    const prevButton = document.createElement('button');
    prevButton.textContent = 'Previous';
    prevButton.disabled = currentPage === 0;
    prevButton.onclick = () => loadCourses(currentPage - 1);
    paginationContainer.appendChild(prevButton);

    // Display page numbers
    for (let i = 0; i < totalPages; i++) {
        const pageButton = document.createElement('button');
        pageButton.textContent = i + 1;
        pageButton.onclick = () => loadCourses(i);
        if (i === currentPage) {
            pageButton.disabled = true; // Disable the current page button
        }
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

// Enrollment functionality (example)
function viewCourseDetails(courseId) {
    console.log(`Enrolled in course with ID: ${courseId}`);
    localStorage.setItem("CourseId", courseId);
    window.location.href = "/MainUI/ViewCourseDetails";
}


