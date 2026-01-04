const VocabContainer = document.getElementById('VocabContainer');
const GrammarContainer = document.getElementById('GrammarContainer');
const optionsMenu = document.getElementById('optionsMenu');
const VocabItemList = document.getElementById('VocabContainer');
const GrammarItemList = document.getElementById('GrammarContainer');



document.getElementById("AddVocabBtt").addEventListener("click",function (event){
    event.preventDefault();

    // Collect vocabulary data

    const VocabData = {

        vocabulary: document.getElementById("Vocabulary").value,
        meaning: document.getElementById("Meaning").value,
        phonetic: document.getElementById("Phonetic").value,

    };
    console.log("Sending vocabulary data:", JSON.stringify(VocabData));
    fetch("/Addvocab", {
        method: "POST",
        headers: {
            "Content-Type": "application/json"
        },
        body: JSON.stringify(VocabData)
    }).then(response => {
        console.log("Response in add vocabulary")
        console.log(response);
        return response.json();  // Parse JSON response
    }).then(data => {

        console.log("Hello but in add vocabulary fetch data: ")
        console.log(data)
       // console.log("Type of data:", typeof data); // Should return "object"


        if (data["Response"] === "True") {
            console.log("Hello in add vocabulary but The data is true");
            console.log(data)

            document.getElementById("Vocabulary").value = "";
            document.getElementById("Meaning").value = "";
            document.getElementById("Phonetic").value = "";
            addVocabEntry(data);

        }

    })
        .catch(error => console.error('Error fetching data:', error));
});


function addVocabEntry(data) {

    // Create a div for each session entry
    const VocabDiv = document.createElement('div');
    VocabDiv.id = "Vocab_id:"+ data["Vocab_id"];
    VocabDiv.style.padding = '10px';
    VocabDiv.style.borderBottom = '1px solid #ddd';
    VocabDiv.style.cursor = 'pointer';

    // Add text content with session data
    VocabDiv.textContent = ` Vocabulary: ${data["Vocabulary"]}, Meaning: ${data["Vocab_meaning"]}, Phonetic: ${data["Vocab_phonetic"]}, `;

    // Add an event listener for interaction (e.g., click to highlight or edit)
    VocabDiv.addEventListener('click', showOptionsMenu);

    // Append the new session div to the container
    VocabContainer.appendChild(VocabDiv);
}






document.getElementById("AddGrammarBtt").addEventListener("click",function (event){
    event.preventDefault();

    // Collect vocabulary data

    const GrammarData = {

        grammarname: document.getElementById("GrammarName").value,
        formula: document.getElementById("Formula").value,
        example: document.getElementById("Example").value,
        usage: document.getElementById("Usage").value,


    };
    console.log("Sending grammar data:", JSON.stringify(GrammarData));
    fetch("/Addgrammar", {
        method: "POST",
        headers: {
            "Content-Type": "application/json"
        },
        body: JSON.stringify(GrammarData)
    }).then(response => {
        console.log("Response in add grammar")
        console.log(response);
        return response.json();  // Parse JSON response
    }).then(data => {

        console.log("Hello but in add grammar fetch data: ")
        console.log(data)
        // console.log("Type of data:", typeof data); // Should return "object"


        if (data["Response"] === "True") {
            console.log("Hello in add grammar but The data is true");
            console.log(data)

            document.getElementById("GrammarName").value = "";
            document.getElementById("Formula").value = "";
            document.getElementById("Usage").value = "";
            document.getElementById("Example").value = "";

            addGrammarEntry(data);

        }

    })
        .catch(error => console.error('Error fetching data:', error));
});


function addGrammarEntry(data) {
    // Create a div for each session entry
    const GrammarDiv = document.createElement('div');
    GrammarDiv.id = "Grammar_id:"+data["Grammar_id"];
    GrammarDiv.style.padding = '10px';
    GrammarDiv.style.borderBottom = '1px solid #ddd';
    GrammarDiv.style.cursor = 'pointer';

    // Add text content with session data
    GrammarDiv.innerHTML = `Grammar: ${data["Grammar"]}<br>
        Grammar Example: ${data["Grammar_example"]}<br>
        Grammar Formula: ${data["Grammar_formula"]}<br>
        Grammar Usage: ${data["Grammar_usage"]}`;


    // Add an event listener for interaction (e.g., click to highlight or edit)
    GrammarDiv.addEventListener('click', showOptionsMenu);

    // Append the new session div to the container
    GrammarContainer.appendChild(GrammarDiv);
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
    if (!optionsMenu.contains(event.target) && !VocabItemList.contains(event.target)&& !GrammarItemList.contains(event.target)) {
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


    if(typePart === "Vocab_id")
    {
        console.log(typePart);

        let text = clickedItem.textContent;


        const vocabMatch = text.match(/Vocabulary:\s*([^,]+)/);
        const meaningMatch = text.match(/Meaning:\s*([^,]+)/);
        const phoneticMatch = text.match(/Phonetic:\s*([^,]+)/);

        const vocabId = idPart;
        const vocabulary = vocabMatch ? vocabMatch[1].trim() : null;
        const meaning = meaningMatch ? meaningMatch[1].trim() : null;
        const phonetic = phoneticMatch ? phoneticMatch[1].trim() : null;





        optionsMenu.style.display = 'none';

        document.getElementById("Vocabulary").value = vocabulary;
        document.getElementById("Meaning").value = meaning;
        document.getElementById("Phonetic").value = phonetic;
        VocabContainer.removeChild(clickedItem);
        document.getElementById("AddVocabBtt").style.display = "none" ;
        document.getElementById("EditVocabBtt").style.display = "block" ;



        const editButton = document.getElementById("EditVocabBtt");
        editButton.replaceWith(editButton.cloneNode(true));
        document.getElementById("EditVocabBtt").addEventListener("click", function (event){
            const VocabData = {

                id: vocabId,
                vocabulary: document.getElementById("Vocabulary").value,
                meaning: document.getElementById("Meaning").value,
                phonetic: document.getElementById("Phonetic").value,

            };
            console.log("Sending data: ")
            console.log(VocabData);


            fetch("/Editvocab", {
                method: "PUT",
                headers: {
                    "Content-Type": "application/json"
                },
                body: JSON.stringify(VocabData)
            }).then(response => {
                console.log("Response in edit vocab")
                console.log(response);
                return response.json();  // Parse JSON response
            }).then(data => {

                console.log("Hello but in edit vocab fetch data: ")
                console.log(data)

                if(data["Response"]==="True")
                {
                    console.log(data);
                    addVocabEntry(data);
                    document.getElementById("Vocabulary").value = "";
                    document.getElementById("Meaning").value = "";
                    document.getElementById("Phonetic").value = "";
                    document.getElementById("AddVocabBtt").style.display = "block" ;
                    document.getElementById("EditVocabBtt").style.display = "none" ;
                }


            }

            )});




        }
    else if(typePart === "Grammar_id")
    {
        console.log(typePart);
        optionsMenu.style.display = 'none';

        const grammarId = idPart;
        const lines = clickedItem.childNodes; // Get all child nodes of the clicked item

        let grammar = null;
        let example = null;
        let formula = null;
        let usage = null;

        lines.forEach((node) => {
            if (node.nodeType === Node.TEXT_NODE && node.textContent.trim().length > 0) {
                const text = node.textContent.trim();
                if (text.startsWith("Grammar:")) {
                    grammar = text.replace("Grammar:", "").trim();
                } else if (text.startsWith("Grammar Example:")) {
                    example = text.replace("Grammar Example:", "").trim();
                } else if (text.startsWith("Grammar Formula:")) {
                    formula = text.replace("Grammar Formula:", "").trim();
                } else if (text.startsWith("Grammar Usage:")) {
                    usage = text.replace("Grammar Usage:", "").trim();
                }
            }
        });

        // Set the values in the respective form fields
        document.getElementById("GrammarName").value = grammar;
        document.getElementById("Formula").value = formula;
        document.getElementById("Example").value = example;
        document.getElementById("Usage").value = usage;


        GrammarContainer.removeChild(clickedItem);
        document.getElementById("AddGrammarBtt").style.display = "none" ;
        document.getElementById("EditGrammarBtt").style.display = "block" ;



        const editButton = document.getElementById("EditGrammarBtt");
        editButton.replaceWith(editButton.cloneNode(true));
        document.getElementById("EditGrammarBtt").addEventListener("click", function (){
            const GrammarData = {

                id: grammarId,
                grammarname: document.getElementById("GrammarName").value,
                formula: document.getElementById("Formula").value,
                usage: document.getElementById("Usage").value,
                example: document.getElementById("Example").value,
            };
            console.log("Sending data: ")
            console.log(GrammarData);


            fetch("/Editgrammar", {
                method: "PUT",
                headers: {
                    "Content-Type": "application/json"
                },
                body: JSON.stringify(GrammarData)
            }).then(response => {
                console.log("Response in edit grammar")
                console.log(response);
                return response.json();  // Parse JSON response
            }).then(data => {

                    console.log("Hello but in edit vocab fetch data: ")
                    console.log(data)
                    if(data["Response"]==="True")
                    {
                        console.log(data);
                        addGrammarEntry(data);
                        document.getElementById("Formula").value = "";
                        document.getElementById("Example").value = "";
                        document.getElementById("Usage").value = "";
                        document.getElementById("GrammarName").value = "";
                        document.getElementById("AddGrammarBtt").style.display = "block" ;
                        document.getElementById("EditGrammarBtt").style.display = "none" ;
                    }


                }

            )});




    }

}
function deleteItem(clickedItem)
{
    let fullString = clickedItem.id;
    let idPart = fullString.split(":")[1];
    let typePart = fullString.split(":")[0];
    console.log(idPart);
    console.log(typePart);


    if(typePart === "Vocab_id") {
        optionsMenu.style.display = 'none';

        fetch(`/Delvocab/${idPart}`, {
            method: "DELETE",
            headers: {
                "Content-Type": "application/json"
            },
        }).then(response => {
            console.log("Response in del vocab")
            console.log(response);
            return response.json();  // Parse JSON response
        }).then(data => {

            console.log("Hello but in delete vocab fetch data: ")
            console.log(data)
            if (data["Response"] === "True") {
                VocabContainer.removeChild(clickedItem);
            }


        });

    }
    else if(typePart==="Grammar_id")
    {
        optionsMenu.style.display = 'none';

        fetch(`/Delgrammar/${idPart}`, {
            method: "DELETE",
            headers: {
                "Content-Type": "application/json"
            },
        }).then(response => {
            console.log("Response in del grammar")
            console.log(response);
            return response.json();  // Parse JSON response
        }).then(data => {

            console.log("Hello but in delete grammar fetch data: ")
            console.log(data)
            if (data["Response"] === "True") {
                GrammarContainer.removeChild(clickedItem);
            }


        });

    }
}


document.addEventListener("DOMContentLoaded", () => {
    optionsMenu.style.display = 'none';

    const sessionMode = localStorage.getItem("sessionMode"); // "add" or "edit"

    if (sessionMode === "edit") {
        const sessionData = JSON.parse(localStorage.getItem("sessionData"));
        if (sessionData) {
            console.log("Populating page with session data:", sessionData);

            // Populate session details
            document.getElementById("SessionName").textContent = sessionData.sessionName;

            console.log(sessionData);



            console.log(sessionData.vocab); // Log the entire vocab array


            if (sessionData.vocab && sessionData.vocab.length > 0) {
                sessionData.vocab.forEach((vocabEntry, index) => { // Loop through each vocab entry
                    // Extract properties from the current vocab entry
                    const VocabData = {
                        Vocab_id: vocabEntry.id,
                        Vocabulary: vocabEntry.vocabulary,      // Use vocabEntry, not sessionData.vocab
                        Vocab_meaning: vocabEntry.meaning,      // Use vocabEntry for accessing properties
                        Vocab_phonetic: vocabEntry.phonetic    // Use vocabEntry for phonetic
                    };

                    console.log(`Vocab ${index + 1}:`, VocabData); // Log the vocab data

                    // Create a new list item or process the vocab entry
                    addVocabEntry(VocabData);
                });

                console.log(sessionData.grammar); // Log the entire grammar array
                    // Check if grammar exists and has entries
                if (sessionData.grammar && sessionData.grammar.length > 0) {
                    sessionData.grammar.forEach((grammarEntry, index) => { // Loop through each grammar entry
                        // Extract properties from the current grammar entry
                        const GrammarData = {
                            Grammar_id: grammarEntry.id,
                            Grammar: grammarEntry.grammarname, // Access properties from grammarEntry
                            Grammar_formula: grammarEntry.formula,        // Use grammarEntry for formula
                            Grammar_example: grammarEntry.example,        // Use grammarEntry for example
                            Grammar_usage: grammarEntry.usage             // Use grammarEntry for usage
                        };

                        console.log(`Grammar ${index + 1}:`, GrammarData); // Log the grammar data

                        // Pass the GrammarData object to addGrammarEntry
                        addGrammarEntry(GrammarData);
                    });
                } else {
                    console.error("No grammar data found or grammar is empty.");
                }


            } else {
                console.error("No vocab data found or vocab is empty.");
            }





            // Clear session data from localStorage after usage
            localStorage.removeItem("sessionMode");
            localStorage.removeItem("sessionData");
        } else {
            localStorage.removeItem("sessionMode");
            localStorage.removeItem("sessionData");
            console.error("No session data found in localStorage.");
        }
    }
});


