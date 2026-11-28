const courseId = window.activeCourseId ?? localStorage.getItem("courseId");
let sessionData;
const FlCard = document.getElementById("FlashCardButton");
FlCard.addEventListener('click', () => {
    const query = new URLSearchParams({ courseId, lessonId: sessionData.id });
    window.location.href = FlCard.dataset.deckUrl + '?' + query;
});
function initializePage() {
    // Retrieve session data from local storage
    try {
        sessionData = window.activeLesson ?? JSON.parse(localStorage.getItem('Session'));
        if (!sessionData) {
            return;
        }
        // Populate session details
        document.getElementById('sessionName').querySelector('span').textContent = sessionData.sessionName || 'N/A';
        document.getElementById('sessionNumber').querySelector('span').textContent = sessionData.ordinalNumbers || 'N/A';
        renderLessonMaterial(sessionData);
        const exercises = loadLessonExercises(courseId, sessionData.id);

        // Populate vocabulary list
        const vocabularyList = document.getElementById('vocabularyList');
        vocabularyList.innerHTML = ''; // Clear existing content

        if (sessionData.vocab && sessionData.vocab.length > 0) {
            sessionData.vocab.forEach(vocab => {

                const li = document.createElement('li');
                li.className = 'vocab-item item';
                li.innerHTML = `
                    <div class="cover">Click to Reveal</div>
                    <div class="hidden-content"><strong></strong> <span></span></div>`;
                li.querySelector('strong').textContent = vocab.vocabulary;
                li.querySelector('span').textContent = `(${vocab.phonetic || 'N/A'}): ${vocab.meaning || 'N/A'}`;
                vocabularyList.appendChild(li);
            });
            if (courseId && sessionData.id) {
                FlCard.style.display = 'block';
            }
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
                        <strong></strong>: <span></span><br>
                        <em>Example:</em> <span></span><br>
                        <em>Usage:</em> <span></span>
                    </div>`;
                li.querySelector('strong').textContent = grammar.grammarname;
                const [formula, example, usage] = li.querySelectorAll('span');
                formula.textContent = grammar.formula || 'N/A';
                example.textContent = grammar.example || 'N/A';
                usage.textContent = grammar.usage || 'N/A';
                grammarList.appendChild(li);
            });
        } else {
            grammarList.innerHTML = '<li>No grammar available.</li>';
        }

        // Add reveal effect to items
        addRevealEffect();
        checkAllRevealed();
        const skill = new URLSearchParams(location.search).get('skill');
        if (['listening', 'reading', 'vocabulary', 'grammar'].includes(skill)) {
            const section = document.getElementById(skill + 'Material');
            const reveal = () => {
                section.hidden = false;
                section.scrollIntoView({block: 'start'});
            };
            if (section.hidden && exercises) exercises.then(reveal);
            else reveal();
        }
    } catch (error) {
        console.error("Error parsing session data:", error);
    }
}

function renderLessonMaterial(lesson) {
    const audio = document.getElementById('lessonAudio');
    const listening = document.getElementById('listeningMaterial');
    const externalLink = /^https:\/\//i.test(lesson.audioUrl || '') ? lesson.audioUrl : '';
    const uploadedLink = lesson.audioUploaded && courseId && lesson.id
        ? `${listening.dataset.courseRoot}/${encodeURIComponent(courseId)}/lessons/${encodeURIComponent(lesson.id)}/audio`
        : '';
    if (uploadedLink || externalLink) {
        audio.src = uploadedLink || externalLink;
        audio.hidden = false;
    }

    document.getElementById('lessonTranscript').textContent = lesson.transcript || '';
    listening.hidden = audio.hidden && !lesson.transcript;
    if (audio.hidden && lesson.transcript && 'speechSynthesis' in window) {
        const button = document.getElementById('readTranscript');
        button.hidden = false;
        button.addEventListener('click', () => {
            const utterance = new SpeechSynthesisUtterance(lesson.transcript);
            utterance.lang = 'en-US';
            speechSynthesis.cancel();
            speechSynthesis.speak(utterance);
        });
    }

    document.getElementById('lessonPassage').textContent = lesson.passage || '';
    document.getElementById('lessonReadingTranslation').textContent = lesson.readingTranslation || '';
    document.getElementById('readingTranslation').hidden = !lesson.readingTranslation;
    document.getElementById('lessonReadingPrompt').textContent = lesson.readingPrompt || '';
    document.getElementById('readingMaterial').hidden =
        !lesson.passage && !lesson.readingTranslation && !lesson.readingPrompt;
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
        .then(() => {
            window.location.href = "/MainUI/ViewEnrolledCourseDetails?" + new URLSearchParams({courseId});
        })
        .catch((error) => console.error("Error:", error));

}

// Initialize the page when loaded
document.addEventListener('DOMContentLoaded', initializePage);
