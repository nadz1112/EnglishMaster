(() => {
    const vocabulary = document.querySelector('[data-vocabulary]');
    if (!vocabulary) return;

    const cards = [...vocabulary.querySelectorAll('[data-word]')];
    if (!cards.length) return;
    const navigation = vocabulary.querySelector('[data-vocabulary-navigation]');
    const position = navigation.querySelector('[data-word-position]');
    const meter = navigation.querySelector('progress');
    const previous = navigation.querySelector('[data-word-previous]');
    const next = navigation.querySelector('[data-word-next]');
    let current = 0;

    function showWord(index) {
        cards[current].hidden = true;
        current = index;
        cards[current].hidden = false;
        meter.value = current + 1;
        position.textContent = (current + 1) + ' / ' + cards.length + uiText(" words", " từ");
        previous.disabled = current === 0;
        next.disabled = current === cards.length - 1;
    }

    for (const card of cards) {
        card.hidden = true;
        const definition = card.querySelector('.vocabulary-definition');
        const flip = card.querySelector('[data-vocabulary-flip]');
        definition.hidden = true;
        flip.hidden = false;
        flip.setAttribute('aria-expanded', 'false');
        flip.addEventListener('click', () => {
            definition.hidden = !definition.hidden;
            flip.setAttribute('aria-expanded', String(!definition.hidden));
            flip.textContent = definition.hidden ? uiText("Show meaning", "Xem nghĩa") : uiText("Hide meaning", "Ẩn nghĩa");
        });
        const speak = card.querySelector('[data-pronounce]');
        if ('speechSynthesis' in window) {
            speak.hidden = false;
            speak.addEventListener('click', () => {
                const word = new SpeechSynthesisUtterance(speak.dataset.pronounce);
                word.lang = 'en-US';
                speechSynthesis.cancel();
                speechSynthesis.speak(word);
            });
        }
    }
    for (const button of vocabulary.querySelectorAll('[data-show-word]')) {
        button.hidden = false;
        button.nextElementSibling.hidden = true;
        button.addEventListener('click', () => {
            showWord(Number(button.dataset.showWord));
            document.getElementById('lesson-content').scrollIntoView({block: 'start'});
            cards[current].querySelector('[data-vocabulary-flip]').focus({preventScroll: true});
        });
    }
    navigation.hidden = false;
    previous.addEventListener('click', () => showWord(current - 1));
    next.addEventListener('click', () => showWord(current + 1));
    showWord(0);

    const words = cards.map(card => ({
        name: card.querySelector('h3').textContent.trim(),
        meaning: card.querySelector('.vocabulary-definition strong').textContent.trim()
    }));
    const selection = [...new Map(words.filter(word => word.name && word.meaning)
        .map(word => [word.name.toLowerCase(), word])).values()].slice(0, 5);
    const meanings = [...new Set(selection.map(word => word.meaning))].sort((a, b) => a.localeCompare(b, 'vi'));
    if (meanings.length < 2) return;

    const practice = vocabulary.querySelector('[data-vocabulary-practice]');
    const questions = practice.querySelector('[data-vocabulary-questions]');
    const form = practice.querySelector('form');
    const score = practice.querySelector('[role="status"]');
    const answers = selection.map((word, index) => {
        const label = document.createElement('label');
        const term = document.createElement('strong');
        term.textContent = (index + 1) + '. ' + word.name;
        const select = document.createElement('select');
        select.required = true;
        select.add(new Option(uiText("Choose a meaning", "Chọn nghĩa"), ''));
        for (const meaning of meanings) select.add(new Option(meaning, meaning));
        label.append(term, select);
        questions.append(label);
        return select;
    });
    questions.addEventListener('change', event => {
        delete event.target.closest('label').dataset.correct;
        score.textContent = '';
    });
    form.addEventListener('submit', event => {
        event.preventDefault();
        let correct = 0;
        answers.forEach((select, index) => {
            const match = select.value === selection[index].meaning;
            select.closest('label').dataset.correct = String(match);
            if (match) correct++;
        });
        score.textContent = correct + ' / ' + answers.length + uiText(" correct.", " câu đúng.");
    });
    practice.hidden = false;
    document.querySelector('[data-vocabulary-practice-link]').hidden = false;
})();
