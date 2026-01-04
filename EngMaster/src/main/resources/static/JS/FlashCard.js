// Function to flip a card
function flipCard(card) {
    const innerCard = card.querySelector('.flashcard-inner');
    // Toggle the flip effect
    if (innerCard.style.transform === 'rotateY(180deg)') {
        innerCard.style.transform = 'rotateY(0deg)';
    } else {
        innerCard.style.transform = 'rotateY(180deg)';
    }
}

// Function to load flashcards from local storage
function loadFlashcards() {
    try {
        // Retrieve data from local storage
        const flashcardsData = localStorage.getItem('Vocab');
        if (!flashcardsData) {
            alert('No flashcard data found in local storage.');
            return;
        }

        // Parse the data into JSON format
        const flashcards = JSON.parse(flashcardsData);

        // Clear existing flashcards
        const flashcardContainer = document.getElementById('flashcard-container');
        flashcardContainer.innerHTML = ''; // Clear any previous cards

        // Dynamically create flashcard elements
        flashcards.forEach(flashcard => {
            const cardElement = document.createElement('div');
            cardElement.classList.add('col-md-3', 'col-sm-6'); // Bootstrap grid class for responsiveness

            cardElement.innerHTML = `
                <div class="flashcard" onclick="flipCard(this)">
                    <div class="flashcard-inner">
                        <div class="flashcard-front">
                            <h2>${flashcard.vocabulary}</h2>
                        </div>
                        <div class="flashcard-back">
                            <h2>${flashcard.meaning}</h2>
                        </div>
                    </div>
                </div>
            `;

            // Append the new flashcard to the container
            flashcardContainer.appendChild(cardElement);
        });
    } catch (error) {
        console.error('Error loading flashcards:', error);
        alert('An error occurred while loading flashcards. Please try again.');
    }
}

// Initialize flashcards on page load
document.addEventListener('DOMContentLoaded', () => {
    loadFlashcards(); // Load flashcards when the page loads
});
