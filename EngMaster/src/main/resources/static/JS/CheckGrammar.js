document.getElementById("check-btn").addEventListener("click", checkGrammarWithAPI);

async function checkGrammarWithAPI() {
    const inputText = document.getElementById('inputText').value.trim();
    const resultDiv = document.getElementById('result-output'); // Corrected ID here

    if (!inputText) {
        alert('Please enter text to check.');
        return;
    }

    try {
        const response = await fetch('https://api.languagetoolplus.com/v2/check', {
            method: 'POST',
            headers: { 'Content-Type': 'application/x-www-form-urlencoded' },
            body: new URLSearchParams({
                text: inputText,
                language: 'en-US',
            }),
        });

        const data = await response.json();

        if (data.matches.length > 0) {
            const mistakes = data.matches.map(match => match.message);
            resultDiv.innerHTML = `
                <p><i class="fas fa-exclamation-circle icon"></i> Found mistakes:</p>
                <ul>${mistakes.map(m => `<li>${m}</li>`).join('')}</ul>`;
            resultDiv.style.color = 'red';
        } else {
            resultDiv.innerHTML = '<p><i class="fas fa-check-circle icon"></i> No mistakes found!</p>';
            resultDiv.style.color = 'green';
        }
    } catch (error) {
        console.error('Error checking grammar:', error);
        resultDiv.innerHTML = '<p>Error checking grammar. Please try again later.</p>';
    }
}
