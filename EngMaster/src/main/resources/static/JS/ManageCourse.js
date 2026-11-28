document.addEventListener("DOMContentLoaded", () => {
    let currentPage = 0; // Start from the first page
    const pageSize = 9; // Define number of courses per page

    // Initial fetch to load courses
    function fetchCourses() {
        fetch(`/LoadCourse?page=${currentPage}&size=${pageSize}`, {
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
                console.log(data);
                renderCourses(data.content); // Update with fetched courses
                totalPages = data.totalPages || 0; // Total pages from server response
                updatePaginationControls(data.totalPages);
            })
            .catch(error => console.error('Error fetching data:', error));
    }

    // Function to render courses on the page
    function renderCourses(courseList) {
        const courseGrid = document.getElementById('courseGrid');
        courseGrid.innerHTML = ''; // Clear existing courses
        if (courseList && courseList.length) {
            courseList.forEach(course => {
                const courseImage = course.coverUrl ? encodeURI(course.coverUrl) : course.imageAvatar
                    ? `data:image/png;base64,${course.imageAvatar}`
                    : "https://via.placeholder.com/300x160"; // Default placeholder if no image
                const courseCard = `
                    <div class="course-card">
                        <div class="course-image">
                            <img src="${courseImage}" alt="${course.courseName}">
                        </div>
                        <div class="course-details">
                            <h3>Name: ${course.courseName}</h3>
                            <p class="course-description">
                                Created on ${reformatDate(course.dateCreated)}<br>
                                Difficulty: ${course.difficulty}<br>
                                Level: ${course.level}
                            </p>
                            <div class="course-meta">
                                <span class="sessions">${course.session.length} sessions</span>
                                <span class="tests">${course.tests.length} tests</span>
                            </div>
                        </div>
                        <div class="course-actions">
                            <button class="edit-btn" onclick="editCourse(${course.id})">Edit</button>
                            <button class="delete-btn" onclick="deleteCourse(${course.id})">Delete</button>
                        </div>
                    </div>
                `;
                courseGrid.innerHTML += courseCard;
            });
        } else {
            courseGrid.innerHTML = "<p>No courses available.</p>"; // Display message if no courses
        }
    }

    // Function to update pagination controls (Previous/Next buttons)
    function updatePaginationControls(totalPages) {
        const paginationControls = document.getElementById('paginationControls');
        paginationControls.innerHTML = ''; // Clear existing controls

        if (currentPage > 0) {
            paginationControls.innerHTML += `<button class="btn-pagination" onclick="prevPage()">
                                                             <i class='bx bx-chevron-left'></i> Previous
                                                         </button>`;
        }
        paginationControls.innerHTML += `
                <span class="page-info">
                    Page ${currentPage + 1} of ${totalPages}
                </span>`;


        if (currentPage < totalPages - 1) {
            paginationControls.innerHTML += `<button class="btn-pagination" onclick="nextPage()">
                                                             Next <i class='bx bx-chevron-right'></i>
                                                         </button>`;
        }
    }

    // Function to go to the previous page
    function prevPage() {
        if (currentPage > 0) {
            currentPage--;
            fetchCourses(); // Fetch courses for the previous page
        }
    }

    // Function to go to the next page
    function nextPage() {
        currentPage++;
        fetchCourses(); // Fetch courses for the next page
    }

    window.fetchCourses = fetchCourses;
    window.prevPage = prevPage;
    window.nextPage = nextPage;

    // Initial fetch call to load courses on page load
    fetchCourses();
});

// Function to edit a course
function editCourse(courseId) {
    fetch(`/EditCourse/${courseId}`, {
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
            localStorage.setItem("courseData", JSON.stringify(data));
            localStorage.setItem("courseStatus", "First load");
            window.location.href = "/MainUI/EditCourse";
        })
        .catch(error => console.error('Error fetching course data:', error));
}

// Function to delete a course
function deleteCourse(courseId) {
    if (confirm("Are you sure you want to delete this course?")) {
        fetch(`/DeleteCourse/${courseId}`, {
            method: "DELETE",
            headers: {
                "Content-Type": "application/json",
            },
        })
            .then((response) => {
                if (response.ok) {
                    alert("Course deleted successfully!");
                    fetchCourses(); // Refresh the course list
                } else {
                    alert("Failed to delete the course.");
                }
            })
            .catch(error => console.error('Error deleting course:', error));
    }

// Helper function to reformat the date
 }
function reformatDate(dateString) {
    const date = new Date(dateString);
    const day = String(date.getDate()).padStart(2, '0'); // Ensure two digits
    const month = String(date.getMonth() + 1).padStart(2, '0'); // Months are zero-indexed
    const year = date.getFullYear();
    return `${day}/${month}/${year}`;
}
