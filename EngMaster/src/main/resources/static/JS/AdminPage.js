function OpenPage(page) {
    window.location.href = page; // Redirect to the specified page
}

function toggleSidebar() {
    const sidebar = document.getElementById('sidebar');
    sidebar.classList.toggle('collapsed');
}

// Fetch data dynamically from the server and populate the HTML table
function loadApplications() {
    fetch('/GetRequest') // Replace with your server's API endpoint
        .then(response => {
            if (!response.ok) {
                throw new Error('Network response was not ok ' + response.statusText);
            }
            return response.json();
        })
        .then(data => {
            console.log("Lecturer Applications:", data);

            // Get the table body element
            const tableBody = document.getElementById('applications-table');

            // Clear any existing rows
            tableBody.innerHTML = '';

            // Populate table rows with fetched data
            data.forEach((application, index) => {
                const row = document.createElement('tr');
                row.innerHTML = `
                    <td>${index + 1}</td>
                    <td>${application.fullName}</td>
                    <td>${application.email}</td>
                    <td>${application.phone}</td>
                    <td>${application.degree}</td>
                    <td>${application.experience}</td>
                    <td>${application.coverLetter}</td>                
                    <td>
                        <button title="View User" aria-label="View cv" data-id="${application.id}">
                            <i class="fas fa-eye"></i>
                        </button>
                        <button title="Delete" aria-label="Deny request" data-id="${application.id}">
                            <i class="fas fa-trash-alt"></i>
                        </button>
                        <button title="Accept User" aria-label="Accept request" data-id="${application.id}">
                            <i class="fas fa-check"></i>
                        </button>
                    </td>
                `;

                // Add event listeners to buttons
                const deleteBtn = row.querySelector('button[aria-label="Deny request"]');
                deleteBtn.addEventListener('click', () => deleteItem(application.id));

                const acceptBtn = row.querySelector('button[aria-label="Accept request"]');
                acceptBtn.addEventListener('click', () => acceptItem(application.id));

                const viewCvBtt = row.querySelector('button[aria-label="View cv"]');
                viewCvBtt.addEventListener('click', () => viewCv(application));

                // Append the row to the table
                tableBody.appendChild(row);
            });
        })
        .catch(error => {
            console.error('There was a problem with the fetch operation:', error);

            // Display an error message if data fetching fails
            const errorMessage = document.getElementById('error-message');
            if (errorMessage) {
                errorMessage.textContent = "Failed to load applications. Please try again.";
                errorMessage.style.display = 'block';
            }
        });
}

// Function to handle accept action
// Accept application
function acceptItem(applicationId) {
    console.log("Accepting application with ID:", applicationId);

    // Send a POST request to the server to accept the application
    fetch(`/AcceptRequest/${applicationId}`, {
        method: 'POST',
        headers: {
            'Content-Type': 'application/json', // Ensure the server expects JSON data
        },
    })
        .then(response => {
            if (!response.ok) {
                // If the response is not OK, throw an error with the response status text
                return response.text().then(text => {
                    throw new Error(text || 'Failed to delete application.');
                });
            }
            return response.text(); // Handle plain text response
        })
        .then(data => {
            console.log("Application deleted:", data);
            loadApplications(); // Reload the applications list
        })
        .catch(error => {
            console.error('Error deleting the application:', error);
            alert(error.message); // Show error message from server
        });
}

// Delete application
function deleteItem(applicationId) {
    console.log("Deleting application with ID:", applicationId);

    // Send a DELETE request to the server to delete the application
    fetch(`/DeleteRequest/${applicationId}`, {
        method: 'DELETE',
        headers: {
            'Content-Type': 'application/json', // Ensure the server expects JSON data
        },
    })
        .then(response => {
            if (!response.ok) {
                // If the response is not OK, throw an error with the response status text
                return response.text().then(text => {
                    throw new Error(text || 'Failed to delete application.');
                });
            }
            return response.text(); // Handle plain text response
        })
        .then(data => {
            console.log("Application deleted:", data);
            loadApplications(); // Reload the applications list
        })
        .catch(error => {
            console.error('Error deleting the application:', error);
            alert(error.message); // Show error message from server
        });
}

// Function to handle view CV action

function viewCv(application) {
    console.log("View application details for:", application);

    // Check if there's a CV in the application data
    if (application.cvFile) {
        let cvFile = application.cvFile;

        // Check if the cvFile is a Base64 encoded string and if it includes the proper prefix
        if (!cvFile.startsWith('data:application/pdf;base64,')) {
            // If the prefix is missing, add it
            cvFile = 'data:application/pdf;base64,' + cvFile;
        }

        // Now, we should have a valid Base64-encoded string with the proper prefix
        downloadCv(application.fullName, cvFile);  // Pass the applicant's full name along with the Base64 data
    } else {
        alert("No CV found for this application.");
    }
}

function downloadCv(applicantName, base64Data) {
    // Create a Blob from the Base64 data (convert it to a byte array first)
    const byteCharacters = atob(base64Data.split(',')[1]);  // Decode Base64
    const byteArrays = [];

    for (let offset = 0; offset < byteCharacters.length; offset += 1024) {
        const slice = byteCharacters.slice(offset, offset + 1024);
        const byteNumbers = new Array(slice.length);
        for (let i = 0; i < slice.length; i++) {
            byteNumbers[i] = slice.charCodeAt(i);
        }
        const byteArray = new Uint8Array(byteNumbers);
        byteArrays.push(byteArray);
    }

    // Create a Blob from the byte array
    const blob = new Blob(byteArrays, { type: 'application/pdf' });

    // Create a temporary download link
    const link = document.createElement('a');
    link.href = URL.createObjectURL(blob);

    // Use the applicant's name in the file name (sanitize the name to avoid issues with special characters)
    const sanitizedFileName = applicantName.replace(/[^\w\s]/gi, '') + '_CV.pdf';
    link.download = sanitizedFileName;  // The file will be named after the applicant's full name

    document.body.appendChild(link);

    // Trigger the download
    link.click();

    // Remove the link element from the DOM after the download
    document.body.removeChild(link);
}

// Function to handle delete action


// Load applications when the page loads
window.onload = loadApplications;
