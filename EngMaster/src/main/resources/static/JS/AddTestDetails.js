const optionsMenu = document.getElementById('optionsMenu');
const QuizzContainer = document.getElementById("QuizzContainer");

document.getElementById("AddQuizzBtt").addEventListener("click",function (event){
    event.preventDefault();

    // Collect Test data

    const QuizzData = {
        title: document.getElementById("Title").value,
        num: document.getElementById("QuizzNumber").value,
        answerA: document.getElementById("AnswerA").value,
        answerB  : document.getElementById("AnswerB").value,
        answerC: document.getElementById("AnswerC").value,
        answerD: document.getElementById("AnswerD").value,
        correctAnswer: document.getElementById("CorrectAnswer").value,
    };
    console.log("Sending Quizz data:", JSON.stringify(QuizzData));
    fetch("/Addquizz", {
        method: "POST",
        headers: {
            "Content-Type": "application/json"
        },
        body: JSON.stringify(QuizzData)
    }).then(response => {
        console.log("Response in add Test details")
        console.log(response);
        return response.json();  // Parse JSON response
    }).then(data => {

        console.log("Hello but in add Test details fetch data: ")
        console.log(data)
        // console.log("Type of data:", typeof data); // Should return "object"


        if (data["Response"] === "True") {
            console.log("Hello in add Test details but The data is true");
            console.log(data)

            document.getElementById("Title").value=""
            document.getElementById("QuizzNumber").value=""
            document.getElementById("AnswerA").value=""
            document.getElementById("AnswerB").value=""
            document.getElementById("AnswerC").value=""
            document.getElementById("AnswerD").value=""
            document.getElementById("CorrectAnswer").value=""

            addQuizzEntry(data);

        }

    })
        .catch(error => console.error('Error fetching data:', error));
});


function addQuizzEntry(data) {

    // Create a div for each session entry
    const QuizzDiv = document.createElement('div');
    QuizzDiv.id = "Quizz_id:"+ data["Quizz_id"];
    QuizzDiv.style.padding = '10px';
    QuizzDiv.style.borderBottom = '1px solid #ddd';
    QuizzDiv.style.cursor = 'pointer';

    // Add text content with session data
    QuizzDiv.innerHTML = `
         Num: ${data["Quizz_Number"]}<br>
         Title: ${data["Title"]}<br>    
         Answer A: ${data["Quizz_answer_A"]}<br>
         Answer B: ${data["Quizz_answer_B"]}<br>
         Answer C: ${data["Quizz_answer_C"]}<br>
         Answer D: ${data["Quizz_answer_D"]}<br>
         Correct answer: ${data["Quizz_correct_answer"]}`;


    // Add an event listener for interaction (e.g., click to highlight or edit)
    QuizzDiv.addEventListener('click', showOptionsMenu);

    // Append the new session div to the container
    QuizzContainer.appendChild(QuizzDiv);
}

function showOptionsMenu(event) {
    const clickedItem = event.target;

    console.log("Click Item")
    console.log(clickedItem)
    // Position the menu near the clicked item
    optionsMenu.style.top = `${event.pageY}px`;
    optionsMenu.style.left = `${event.pageX}px`;
    optionsMenu.style.display = 'block';

    document.getElementById('editBtn').onclick = () => editItem(clickedItem);
    document.getElementById('deleteBtn').onclick = () => deleteItem(clickedItem);
}
// Hide the options menu when clicking outside
document.addEventListener('click', (event) => {
    if (!optionsMenu.contains(event.target) && !QuizzContainer.contains(event.target)) {
        optionsMenu.style.display = 'none';
    }
});
function editItem(clickedItem)
{
    let fullString = clickedItem.id;
    let idPart = fullString.split(":")[1];
    let typePart = fullString.split(":")[0];
    console.log(idPart);
    console.log(typePart);


    const lines = clickedItem.childNodes; // Get all child nodes of the clicked item

    let title = null;
    let number = null;
    let answerA = null;
    let answerB = null;
    let answerC = null;
    let answerD = null;
    let correctAnswer = null;

    lines.forEach((node) => {
        if (node.nodeType === Node.TEXT_NODE && node.textContent.trim().length > 0) {
            const text = node.textContent.trim();

            if (text.startsWith("Num:")) {
                number = text.replace("Num:", "").trim();
            } else if (text.startsWith("Title:")) {
                title = text.replace("Title:", "").trim();
            } else if (text.startsWith("Answer A:")) {
                answerA = text.replace("Answer A:", "").trim();
            } else if (text.startsWith("Answer B:")) {
                answerB = text.replace("Answer B:", "").trim();
            } else if (text.startsWith("Answer C:")) {
                answerC = text.replace("Answer C:", "").trim();
            } else if (text.startsWith("Answer D:")) {
                answerD = text.replace("Answer D:", "").trim();
            } else if (text.startsWith("Correct answer:")) {
                correctAnswer = text.replace("Correct answer:", "").trim();
            }
        }
    });


// Log the extracted data to verify
    console.log("Title:", title);
    console.log("Answer A:", answerA);
    console.log("Answer B:", answerB);
    console.log("Answer C:", answerC);
    console.log("Answer D:", answerD);
    console.log("Correct Answer:", correctAnswer);



    optionsMenu.style.display = 'none';

    document.getElementById("Title").value = title;
    document.getElementById("QuizzNumber").value = number;
    document.getElementById("AnswerA").value = answerA;
    document.getElementById("AnswerB").value = answerB;
    document.getElementById("AnswerC").value = answerC;
    document.getElementById("AnswerD").value = answerD;
    document.getElementById("CorrectAnswer").value = correctAnswer;

    document.getElementById("AddQuizzBtt").style.display = "none" ;
    document.getElementById("EditQuizzBtt").style.display = "block" ;

    QuizzContainer.removeChild(clickedItem);

    const quizzButton = document.getElementById("EditQuizzBtt");
    quizzButton.replaceWith(quizzButton.cloneNode(true));
    document.getElementById("EditQuizzBtt").addEventListener("click", function (event){
        const QuizzData = {
            id: idPart,
            title: document.getElementById("Title").value,
            num: document.getElementById("QuizzNumber").value,
            answerA: document.getElementById("AnswerA").value,
            answerB  : document.getElementById("AnswerB").value,
            answerC: document.getElementById("AnswerC").value,
            answerD: document.getElementById("AnswerD").value,
            correctAnswer: document.getElementById("CorrectAnswer").value,
        };

        console.log("Sending data: ")
        console.log(QuizzData);


        fetch("/Editquizz", {
            method: "PUT",
            headers: {
                "Content-Type": "application/json"
            },
            body: JSON.stringify(QuizzData)
        }).then(response => {
            console.log("Response in edit Quizz")
            console.log(response);
            return response.json();  // Parse JSON response
        }).then(data => {

                console.log("Hello but in edit Quizz fetch data: ")

                console.log(data)

                if(data["Response"]==="True")
                {
                    console.log(data);
                    addQuizzEntry(data);

                     document.getElementById("Title").value=""
                    document.getElementById("QuizzNumber").value=""
                     document.getElementById("AnswerA").value=""
                     document.getElementById("AnswerB").value=""
                    document.getElementById("AnswerC").value=""
                     document.getElementById("AnswerD").value=""
                     document.getElementById("CorrectAnswer").value=""


                    document.getElementById("AddQuizzBtt").style.display = "block" ;
                    document.getElementById("EditQuizzBtt").style.display = "none" ;
                }


            }

        )});






}

function deleteItem(clickedItem) {
    const fullString = clickedItem.id;
    const [typePart, idPart] = fullString.split(":"); // Destructure the split result

    console.log(`ID Part: ${idPart}`);
    console.log(`Type Part: ${typePart}`);

        optionsMenu.style.display = 'none';

        fetch(`/Delquizz/${idPart}`, {
            method: "DELETE",
            headers: {
                "Content-Type": "application/json"
            },
        })
            .then(response => {
                if (!response.ok) {
                    throw new Error(`HTTP error! Status: ${response.status}`);
                }
                console.log("Response received for delete vocab:");
                return response.json(); // Parse JSON response
            })
            .then(data => {
                console.log(data);

                // Check for a successful response
                if (data && data["Response"] === "True") {
                    QuizzContainer.removeChild(clickedItem); // Remove the item from the DOM
                } else {
                    console.error(`Failed to delete vocab with ID: ${idPart}`);
                    alert("Failed to delete the vocab. Please try again.");
                }
            })
            .catch(error => {
                console.error("Error occurred during delete vocab operation:");
                console.error(error);
                alert("An error occurred while trying to delete the vocab. Please check your connection and try again.");
            });
}



document.addEventListener("DOMContentLoaded", () => {
    optionsMenu.style.display = 'none';
    const testMode = localStorage.getItem("testMode"); // "add" or "edit"
    console.log(testMode)
    if (testMode === "edit") {
        const testData = JSON.parse(localStorage.getItem("testData"));
        if (testData) {
            console.log("Populating page with test data:", testData);

            // Populate test details
            document.getElementById("TestName").textContent = testData.testName;

            console.log(testData.quizz); // Log the quizzes array

            if (testData.quizz && testData.quizz.length > 0) {
                testData.quizz.forEach((quizzEntry, index) => {
                    // Extract properties from the current quiz entry
                    const QuizzData = {
                        Quizz_id: quizzEntry.id,
                        Title: quizzEntry.title,
                        Quizz_Number: quizzEntry.num,
                        Quizz_answer_A: quizzEntry.answerA,
                        Quizz_answer_B: quizzEntry.answerB,
                        Quizz_answer_C: quizzEntry.answerC,
                        Quizz_answer_D: quizzEntry.answerD,
                        Quizz_correct_Answer: quizzEntry.correctAnswer
                    };

                    console.log(`Quiz ${index }:`, QuizzData); // Log the quiz data

                    // Create a new list item or process the quiz entry
                    addQuizzEntry(QuizzData);
                });
            } else {
                console.error("No quiz data found or quiz array is empty.");
            }

            // Clear test data from localStorage after usage
            localStorage.removeItem("testMode");
            localStorage.removeItem("testData");
        }
        else {
            localStorage.removeItem("testMode");
            localStorage.removeItem("testData");
            console.error("No test data found in localStorage.");
        }
    }
});
