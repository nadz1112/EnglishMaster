document.getElementById("SavedCourse").addEventListener("click", function (event) {
    // Prevent default form submission behavior
    event.preventDefault();

    // Create a FormData object
    const formData = new FormData();

    // Append text fields to FormData
    formData.append("courseName", document.getElementById("courseName").value);
    formData.append("difficulty", document.getElementById("difficulty").value);
    formData.append("level", document.getElementById("level").value);
    formData.append("description", document.getElementById("courseDes").value);

    // Append file input to FormData
    const fileInput = document.getElementById("courseImage");
    if (fileInput.files.length > 0) {
        formData.append("courseImage", fileInput.files[0]);
    } else {
        console.error("No file selected.");
    }

    // Send form data via AJAX (fetch)
    fetch("/MakeCourse", {
        method: "POST",
        body: formData, // FormData is automatically handled as 'multipart/form-data'
    })
        .then(response => {
            console.log(response);
            return response.json(); // Parse JSON response
        })
        .then(data => {
            console.log("Server response:", data);
            if (data["redirectUrl"] === "/MakeCourse") {
                console.log("Course created successfully");

                document.getElementById("SavedCourse").disabled = true;
                document.getElementById("SavedCourse").textContent = "Course created";
                document.getElementById("level").disabled = true;
                document.getElementById("courseName").disabled = true;
                document.getElementById("difficulty").disabled = true;
                document.getElementById("course-form").style.display = "none";
                document.getElementById("container-fluid").style.display = "block";
            }
            if (data["redirectUrl"] === "/User/LogIn") {
                console.log("User is null");
                window.location.href = "/User/LogIn";
            }
        })
        .catch(error => console.error("Error fetching data:", error));
});
