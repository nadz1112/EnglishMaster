document.addEventListener('DOMContentLoaded', function() {
    const form = document.querySelector('.registration-form');
    const submitButton = document.getElementById('submitBtt');

    submitButton.addEventListener('click', function(event) {
        event.preventDefault(); // Prevent default form submission

        // Collect form data
        const fullName = document.getElementById('full-name').value;
        const email = document.getElementById('email').value;
        const phone = document.getElementById('phone').value;
        const degree = document.getElementById('degree').value;
        const experience = document.getElementById('experience').value;
        const cv = document.getElementById('cv').files[0]; // Assuming only one file
        const coverLetter = document.getElementById('cover-letter').value;

        // Create a FormData object to handle file data
        const formData = new FormData();
        formData.append("fullName", fullName);
        formData.append("email", email);
        formData.append("phone", phone);
        formData.append("degree", degree);
        formData.append("experience", experience);
        formData.append("cv", cv);  // Attach the file
        formData.append("coverLetter", coverLetter);

        // Send the form data to your Spring backend
        fetch('/BecomeLec', {
            method: 'POST',
            body: formData, // The FormData contains both text and file data
        })
            .then(response => {
                if (response.ok) {
                    alert("Your application has been submitted successfully!");
                    form.reset(); // Reset the form
                } else {
                    alert("Error submitting your application. Please try again.");
                }
            })
            .catch(error => {
                console.error("Error:", error);
                alert("An error occurred. Please try again.");
            });
    });
});
