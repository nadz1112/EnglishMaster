const TestoptionsMenu = document.getElementById('TestoptionsMenu');

document.getElementById("AddTestBtt").addEventListener("click",function (event){
    event.preventDefault();
    // Collect Test data
    const TestData = {

        testName: document.getElementById("TestName").value,
        testNumber: parseInt(document.getElementById("TestNumber").value),  // make sure this is an integer

    };
    console.log("Sending data:", JSON.stringify(TestData));
    fetch("/AddTest", {
        method: "POST",
        headers: {
            "Content-Type": "application/json"
        },
        body: JSON.stringify(TestData)
    }).then(response => {
        console.log(response);
        return response.json();  // Parse JSON response
    }).then(data => {
        console.log("Hello but in add Test fetch data: ")
        console.log(data)


        if (data["redirectUrl"] === "/AddTestDetails") {
            console.log("Hello in add Test but The data is true");

            addTestEntry(data);
            document.getElementById("TestName").value = "";
            document.getElementById("TestNumber").value = "";
            // comment de khoi chuyen
//            window.location.href = "/MainUI/AddTestDetails";

        }

    })
        .catch(error => console.error('Error fetching data:', error));
});

const testContainer = document.getElementById('TestContainer');

// Function to add a session entry to the container
function addTestEntry(data) {
    // Create a div for each session entry
    const testDiv = document.createElement('div');
    testDiv.id = "testDiv_item";
    testDiv.style.padding = '10px';
    testDiv.style.borderBottom = '1px solid #ddd';
    testDiv.style.cursor = 'pointer';

    // Add text content with session data
    testDiv.textContent = `Id: ${data["Test_id"]}, Num: ${data["Test_num"]},Test name: ${data["Test_name"]}, `;

    // Add an event listener for interaction (e.g., click to highlight or edit)

    testDiv.addEventListener("click",showTestoptionsMenu);
    // Additional actions (like editing) could be added here


    // Append the new session div to the container
    testContainer.appendChild(testDiv);
}

function showTestoptionsMenu(event) {

    const clickedItem = event.target;

    console.log("Click Item")
    console.log(clickedItem)
    // Position the menu near the clicked item
    TestoptionsMenu.style.top = `${event.pageY}px`;
    TestoptionsMenu.style.left = `${event.pageX}px`;
    TestoptionsMenu.style.display = 'block';



    document.getElementById('TestEditDetailsBtn').onclick = () => openTestDetails(clickedItem);
    document.getElementById('TestDeleteBtn').onclick = () => deleteTest(clickedItem);
   document.getElementById('TestEditBtn').onclick = () => editTest(clickedItem);

    document.addEventListener('click', (event) => {
        if (!testContainer.contains(event.target)) {
            TestoptionsMenu.style.display = 'none';
        }
    });
}

function openTestDetails(clickedItem) {

    let text = clickedItem.textContent;
    const idMatch = text.match(/Id:\s*([^,]+)/);
    const id = idMatch ? idMatch[1].trim() : null;
    console.log("Sending id: "+id)
    fetch(`/OpenEditTestDetail/${id}`, {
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

function deleteTest(clickedItem) {

    let text = clickedItem.textContent;
    const idMatch = text.match(/Id:\s*([^,]+)/);
    const id = idMatch ? idMatch[1].trim() : null;

    TestoptionsMenu.style.display = 'none';

    fetch(`/Deltest/${id}`, {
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
            testContainer.removeChild(clickedItem);
        }


    });


}

function editTest(clickedItem)
{
    TestoptionsMenu.style.display="none";

    document.getElementById("AddTestBtt").style.display="none";
    document.getElementById("EditTestBtt").style.display="block";


    console.log("Click Item")
    console.log(clickedItem)

    let text = clickedItem.textContent;

    const idMatch = text.match(/Id:\s*([^,]+)/);
    const testNameMatch = text.match(/Test name:\s*([^,]+)/);
    const testNumMatch = text.match(/Num:\s*([^,]+)/);

    const id = idMatch ? idMatch[1].trim() : null;
    const testName = testNameMatch ? testNameMatch[1].trim() : null;
    const testNumber = testNumMatch ? testNumMatch[1].trim() : null;

    document.getElementById("TestName").value=testName;
    document.getElementById("TestNumber").value=testNumber;

    const editButton = document.getElementById("EditTestBtt");
    editButton.replaceWith(editButton.cloneNode(true));
    document.getElementById("EditTestBtt").addEventListener("click", function () {
        const testData = {

            id: id,
           testName: document.getElementById("TestName").value,
            testNumber: parseInt(document.getElementById("TestNumber").value),  // make sure this is an integer

        };

        console.log("Sending data")
        console.log(testData)
        fetch("/EditTest", {
            method: "PUT",
            headers: {
                "Content-Type": "application/json"
            },
            body: JSON.stringify(testData)
        }).then(response => {
            console.log(response);
            return response.json();  // Parse JSON response
        }).then(data => {
            console.log("Hello but in edit test fetch data: ")
            console.log(data)
            if (data["Response"] === "True") {

                testContainer.removeChild(clickedItem);

                document.getElementById("TestName").value='';
                document.getElementById("TestNumber").value='';
                document.getElementById("AddTestBtt").style.display="block";
                document.getElementById("EditTestBtt").style.display="none";
                addTestEntry(data)


            }

        })
    })
}
