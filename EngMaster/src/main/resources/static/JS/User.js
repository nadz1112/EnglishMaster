// Function to handle the login form submission

const container = document.querySelector('.container');
const registerBtn = document.querySelector('.register-btn');
const loginBtn = document.getElementById('ChangeLoginBtt');

registerBtn.addEventListener('click', () => {
    container.classList.add('active');
});

loginBtn.addEventListener('click', () => {
    container.classList.remove('active');
});

document.getElementById("LogInBtt").addEventListener("click",function (event){
    event.preventDefault(); // Prevent the form from submitting traditionally
    const user = {
        userName: document.getElementById('username').value,
        passWord: document.getElementById('password').value };
    // Send the login request to the server
    fetch("/User/LogInUser", {
        method: "POST",
        headers: {
            "Content-Type": "application/json"
        },
        body: JSON.stringify(user)
    })
        .then(response => response.json())
        .then(data => {

            if (data.status === "success") {
                // Handle success (e.g., redirect to MainUI)
                window.location.href = data.redirectUrl;
            } else {
                // Handle errors (e.g., show error message)
                alert(data.message);
            }
        })
        .catch(error => {
            // Handle network or unexpected errors
            console.error('Error:', error);
            alert('An unexpected error occurred. Please try again.');
        });

})
