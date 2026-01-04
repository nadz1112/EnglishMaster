const courseId = localStorage.getItem("courseId");
let sessionData;
const FlCard = document.getElementById("FlashCardButton");
FlCard.addEventListener('click', () => {
    window.location.href="/MainUI/FlashCard";
});
function initializePage() {
    // Retrieve session data from local storage
    const sessionDataJSON = localStorage.getItem('Session');
    if (!sessionDataJSON) {
        console.error("Session data not found in local storage.");
        return;
    }

    try {
        sessionData = JSON.parse(sessionDataJSON);
        console.log(sessionData);
        console.log(courseId);
        // Populate session details
        document.getElementById('sessionName').querySelector('span').textContent = sessionData.sessionName || 'N/A';
        document.getElementById('sessionNumber').querySelector('span').textContent = sessionData.ordinalNumbers || 'N/A';

        // Populate vocabulary list
        const vocabularyList = document.getElementById('vocabularyList');
        vocabularyList.innerHTML = ''; // Clear existing content

        if (sessionData.vocab && sessionData.vocab.length > 0) {
            sessionData.vocab.forEach(vocab => {

                const li = document.createElement('li');
                li.className = 'vocab-item item';
                li.innerHTML = `
                    <div class="cover">Click to Reveal</div>
                    <div class="hidden-content">
                        <strong>${vocab.vocabulary}</strong> (${vocab.phonetic || 'N/A'}): 
                        <span>${vocab.meaning || 'N/A'}</span>
                    </div>`;
                vocabularyList.appendChild(li);
            });
            localStorage.setItem("Vocab", JSON.stringify(sessionData.vocab));
        } else {
            vocabularyList.innerHTML = '<li>No vocabulary available.</li>';
        }

        // Populate grammar list
        const grammarList = document.getElementById('grammarList');
        grammarList.innerHTML = ''; // Clear existing content
        if (sessionData.grammar && sessionData.grammar.length > 0) {
            sessionData.grammar.forEach(grammar => {
                const li = document.createElement('li');
                li.className = 'grammar-item item';
                li.innerHTML = `
                    <div class="cover">Click to Reveal</div>
                    <div class="hidden-content">
                        <strong>${grammar.grammarname}</strong>: 
                        <span>${grammar.formula || 'N/A'}</span><br>
                        <em>Example:</em> <span>${grammar.example || 'N/A'}</span><br>
                        <em>Usage:</em> <span>${grammar.usage || 'N/A'}</span>
                    </div>`;
                grammarList.appendChild(li);
            });
        } else {
            grammarList.innerHTML = '<li>No grammar available.</li>';
        }

        // Add reveal effect to items
        addRevealEffect();


    } catch (error) {
        console.error("Error parsing session data:", error);
    }
}

function addRevealEffect() {
    const items = document.querySelectorAll('.item');

    items.forEach(item => {
        const cover = item.querySelector('.cover');
        cover.addEventListener('click', () => {
            item.classList.add('revealed');
            checkAllRevealed(); // Check if all items are revealed
        });
    });
}




function checkAllRevealed() {
    const items = document.querySelectorAll('.item');
    const allRevealed = Array.from(items).every(item => item.classList.contains('revealed'));

    if (allRevealed) {

        document.getElementById("FlashCardButton").style.display= "block";

        document.getElementById("completeSessionBtn").style.display= "block";
        document.getElementById("completeSessionBtn").addEventListener("click", completeSession);

    }
}
function completeSession()
{

    fetch(`/UpdateCourseSessionProgress/${courseId}/${sessionData.id}`, {
        method: "PUT",
        headers: {
            "Content-Type": "application/json"
        }
    }).then((response) => {
        if (!response.ok) {
            throw new Error(`HTTP error! Status: ${response.status}`);
        }
        return response.text();
    })
        .then((data) => {
        console.log(courseId)
        localStorage.setItem("CourseId",courseId);
        window.location.href = "/MainUI/ViewEnrolledCourseDetails";
        })
        .catch((error) => console.error("Error:", error));

}

// Initialize the page when loaded
document.addEventListener('DOMContentLoaded', initializePage);
