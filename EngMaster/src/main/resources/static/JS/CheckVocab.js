async function checkWord() {
    const wordInput = document.getElementById('wordInput').value.trim();
    const resultDiv = document.getElementById('result');

    // Clear previous results
    resultDiv.style.display = 'none';
    resultDiv.innerHTML = '';

    if (!wordInput) {
        alert('Please enter a word.');
        return;
    }

    try {
        // Fetch data from the dictionary API, sài API từ điển
        const response = await fetch(`https://api.dictionaryapi.dev/api/v2/entries/en/${wordInput}`);

        if (!response.ok) {
            throw new Error('Word not found. Please check the spelling and try again.');
        }

        const data = await response.json();

        // Prepare results for display
        let resultHTML = `
            <table>
                <thead>
                    <tr>
                        <th>Word</th>
                        <th>Meaning</th>
                        <th>Phonetic</th>
                        <th>Usage</th>
                    </tr>
                </thead>
                <tbody>
        `;

        data.forEach(entry => {
            const phonetic = entry.phonetic || 'N/A';
            const meanings = entry.meanings || [];

            if (meanings.length === 0) {
                resultHTML += `
                    <tr>
                        <td>${wordInput}</td>
                        <td>No definitions found</td>
                        <td>${phonetic}</td>
                        <td>N/A</td>
                    </tr>
                `;
                return;
            }

            meanings.forEach(meaning => {
                const definition = meaning.definitions[0]?.definition || 'No definition available.';
                const example = meaning.definitions[0]?.example || 'No example available.';

                resultHTML += `
                    <tr>
                        <td>${wordInput}</td>
                        <td>${definition}</td>
                        <td>${phonetic}</td>
                        <td>${example}</td>
                    </tr>
                `;
            });
        });

        resultHTML += `
                </tbody>
            </table>
        `;

        // Update the results display
        resultDiv.innerHTML = resultHTML;
        resultDiv.style.display = 'block';

    } catch (error) {
        alert(error.message);
    }
}
