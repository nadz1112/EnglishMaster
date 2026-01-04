
document.getElementById("AddSessionBtt").addEventListener("click",function (event){
    event.preventDefault();

    // Collect session data
    const sessionData = {

        sessionName: document.getElementById("SessionName").value,
        ordinalNumbers: parseInt(document.getElementById("OrdinalNumbers").value),  // make sure this is an integer
        description: document.getElementById("sessionDes").value
    };

    console.log("Ordinal number datatype:",typeof sessionData.ordinalNumbers);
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
        console.log("Type of data:", typeof data); // Should return "object"


        if (data["redirectUrl"] === "/AddSessionDetails") {
            console.log("Hello in add session but The data is true");
            document.getElementById("SessionName").value = "";
            document.getElementById("OrdinalNumbers").value = "";
            document.getElementById("sessionDes").value = "";
            addSessionEntry(data);

// mới comment để khỏi nhảy nè
//            window.location.href = "/MainUI/AddSessionDetails";

        }

    })
        .catch(error => console.error('Error fetching data:', error));
});


const sessionContainer = document.getElementById('sessionContainer');

// Function to add a session entry to the container
function addSessionEntry(data) {
    // Create a div for each session entry
    const sessionDiv = document.createElement('div');
    sessionDiv.id = "sessionDiv_item";
    sessionDiv.style.padding = '10px';
    sessionDiv.style.borderBottom = '1px solid #ddd';
    sessionDiv.style.cursor = 'pointer';

    // Add text content with session data
    sessionDiv.textContent = `Id: ${data["Session_id"]}, Num: ${data["Session_num"]},Session name: ${data["Session_name"]},Session description: ${data["Session_description"]}, `;

    // Add an event listener for interaction (e.g., click to highlight or edit)

        // Example: Highlight on click
        sessionDiv.addEventListener("click",showSessionOptionsMenu);
        // Additional actions (like editing) could be added here


    // Append the new session div to the container
    sessionContainer.appendChild(sessionDiv);
}

const SessionoptionsMenu = document.getElementById('SessionoptionsMenu');

function showSessionOptionsMenu(event) {

    const clickedItem = event.target;

    console.log("Click Item")
    console.log(clickedItem)
    // Position the menu near the clicked item
    SessionoptionsMenu.style.top = `${event.pageY}px`;
    SessionoptionsMenu.style.left = `${event.pageX}px`;
    SessionoptionsMenu.style.display = 'block';

    document.getElementById('SessionEditDetailsBtn').onclick = () => openSessionDetails(clickedItem);
    document.getElementById('SessionDeleteBtn').onclick = () => delSession(clickedItem);
    document.getElementById('SessionEditBtn').onclick = () => editSession(clickedItem);

    document.addEventListener('click', (event) => {
        if (!sessionContainer.contains(event.target)) {
            SessionoptionsMenu.style.display = 'none';
        }
    });
}

function openSessionDetails (clickedItem)
{
    let text = clickedItem.textContent;
    const idMatch = text.match(/Id:\s*([^,]+)/);
    const id = idMatch ? idMatch[1].trim() : null;
    console.log("Sending id: "+id)
    fetch(`/OpenEditSessionDetail/${id}`, {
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
function editSession (clickedItem)
{
    SessionoptionsMenu.style.display="none";

    document.getElementById("AddSessionBtt").style.display="none";
    document.getElementById("EditSessionBtt").style.display="block";


    console.log("Click Item")
    console.log(clickedItem)

    let text = clickedItem.textContent;


    const idMatch = text.match(/Id:\s*([^,]+)/);
    const sessionNameMatch = text.match(/Session name:\s*([^,]+)/);
    const sessionNumMatch = text.match(/Num:\s*([^,]+)/);
    const sessionDescriptionMatch = text.match(/Session description::\s*([^,]+)/);

    const id = idMatch ? idMatch[1].trim() : null;
    const sessionName = sessionNameMatch ? sessionNameMatch[1].trim() : null;
    const ordinalNumber = sessionNumMatch ? sessionNumMatch[1].trim() : null;
    const description = sessionDescriptionMatch ? sessionDescriptionMatch[1].trim() : null;

    document.getElementById("SessionName").value=sessionName;
    document.getElementById("OrdinalNumbers").value=ordinalNumber;
    document.getElementById("sessionDes").value = description;




    const editButton = document.getElementById("EditSessionBtt");
    editButton.replaceWith(editButton.cloneNode(true));

    document.getElementById("EditSessionBtt").addEventListener("click", function () {
        const sessionData = {

            id: id,
            sessionName: document.getElementById("SessionName").value,
            ordinalNumbers: parseInt(    document.getElementById("OrdinalNumbers").value),  // make sure this is an integer

        };

        console.log("Sending data")
        console.log(sessionData)
        fetch("/EditSession", {
            method: "PUT",
            headers: {
                "Content-Type": "application/json"
            },
            body: JSON.stringify(sessionData)
        }).then(response => {
            console.log(response);
            return response.json();  // Parse JSON response
        }).then(data => {
            console.log("Hello but in edit session fetch data: ")
            console.log(data)
            if (data["Response"] === "True") {
                sessionContainer.removeChild(clickedItem);
                document.getElementById("SessionName").value='';
                document.getElementById("OrdinalNumbers").value='';
                document.getElementById("sessionDes").value='';
                document.getElementById("AddSessionBtt").style.display="block";
                document.getElementById("EditSessionBtt").style.display="none";
                addSessionEntry(data)


            }

        })
    })


}
function delSession(clickedItem)
{
    let text = clickedItem.textContent;
    const idMatch = text.match(/Id:\s*([^,]+)/);
    const id = idMatch ? idMatch[1].trim() : null;

    SessionoptionsMenu.style.display = 'none';

    fetch(`/Delsession/${id}`, {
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
            sessionContainer.removeChild(clickedItem);
        }


    });


}