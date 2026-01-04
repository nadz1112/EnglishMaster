function OpenPage(page) {
    window.location.href = page; // Redirect to the specified page
}

function toggleSidebar() {
    const sidebar = document.getElementById('sidebar');
    sidebar.classList.toggle('collapsed');
}

// Dynamically fetch and add data
async function fetchAndRenderData() {
    try {
        // Mock API endpoint
        const response = await fetch('/GetAccounts'); // Replace with your actual API endpoint
        if (!response.ok) {
            throw new Error('Failed to fetch data');
        }
        const data = await response.json();

        console.log(data);
        // Select the table body
        const tableBody = document.getElementById('data-table-body');
        tableBody.innerHTML = ''; // Clear existing data

        // Render fetched data
        data.forEach((account) => {
            const row = document.createElement('tr');
            row.setAttribute('data-user-id', account.id); // Set data-user-id attribute for easy reference
            row.innerHTML = `
              
                <td>${account.userName}</td>
                <td>${account.role}</td>
                <td>${account.email}</td>
                  <td>
                
                    <button title="Delete" aria-label="Delete User" onclick="deleteUser(${account.id})">
                        <i class="fas fa-trash-alt"></i>
                    </button>
                </td>
            `;
            tableBody.appendChild(row);
        });
    } catch (error) {
        console.error('Error fetching data:', error);
    }
}

async function deleteUser(userId) {
    try {
        console.log(userId);
        const response = await fetch(`/DeleteUser/${userId}`, {
            method: 'DELETE'
        });

        if (!response.ok) {
            throw new Error('Failed to delete user');
        }

        // After successful deletion, reload the data
        console.log(`User with ID ${userId} deleted successfully.`);

        // Reload the data by calling fetchAndRenderData again
        fetchAndRenderData();

    } catch (error) {
        console.error(`Error deleting user with ID ${userId}:`, error);
    }
}

// Fetch data on page load
document.addEventListener('DOMContentLoaded', fetchAndRenderData);
