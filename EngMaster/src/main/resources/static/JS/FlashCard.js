(() => {
    const deck = document.querySelector('.deck-review');
    if (!deck) return;

    const find = selector => deck.querySelector(selector);
    const cards = [...deck.querySelectorAll('.deck-card')];
    const stage = find('[data-deck-stage]');
    const finish = find('[data-deck-finish]');
    const rating = find('[data-deck-rating]');
    const flipButton = find('[data-deck-flip]');
    const soundButton = find('[data-deck-sound]');
    const dueButton = find('[data-deck-due]');
    const restart = find('[data-deck-restart]');
    const progress = find('progress');
    const feedback = find('[data-deck-feedback]');
    const minute = 60_000;
    const intervals = {again: minute, hard: 5 * minute, good: 10 * minute, easy: 4 * 24 * 60 * minute};
    const storageKey = deck.dataset.reviewKey && 'engmaster.flashcards.' + deck.dataset.reviewKey;
    const canSpeak = 'speechSynthesis' in window && 'SpeechSynthesisUtterance' in window;
    let schedule = readSchedule();
    let queue = [];
    let position = 0;
    let activeCard;
    let showingBack = false;
    let refreshTimer;

    function readSchedule() {
        if (!storageKey) return {};
        try {
            const data = JSON.parse(localStorage.getItem(storageKey));
            return data && typeof data === 'object' && !Array.isArray(data) ? data : {};
        } catch {
            return {};
        }
    }

    function dueAt(card) {
        const due = schedule[card.dataset.cardId];
        return Number.isFinite(due) ? due : 0;
    }

    function dueCards() {
        const now = Date.now();
        return cards.filter(card => dueAt(card) <= now);
    }

    function updateProgress() {
        progress.max = queue.length || cards.length;
        progress.value = queue.length ? position : cards.length;
        find('[data-deck-count]').textContent = progress.value + ' / ' + progress.max;
    }

    function setSide(back) {
        showingBack = back;
        activeCard.querySelector('[data-face="front"]').hidden = back;
        activeCard.querySelector('[data-face="back"]').hidden = !back;
        find('[data-deck-face-label]').textContent = back ? uiText('Meaning', 'Mặt nghĩa') : uiText('Word', 'Mặt từ');
        flipButton.textContent = back ? uiText('Show word', 'Xem mặt từ') : uiText('Reveal meaning', 'Lật xem nghĩa');
        rating.hidden = !back;
    }

    function clearAudio() {
        if (canSpeak) window.speechSynthesis.cancel();
        feedback.hidden = true;
    }

    function render(focus = false) {
        if (activeCard) activeCard.hidden = true;
        activeCard = queue[position];
        stage.hidden = !activeCard;
        finish.hidden = Boolean(activeCard);
        updateProgress();
        if (!activeCard) {
            rating.hidden = true;
            find('[data-deck-finish-title]').textContent = queue.length
                ? uiText('Review complete', 'Hoàn thành lượt ôn')
                : uiText('You’re up to date', 'Bạn đã ôn hết thẻ đến hạn');
            updateDue();
            if (focus) (dueButton.hidden ? restart : dueButton).focus();
            return;
        }
        activeCard.hidden = false;
        soundButton.hidden = !canSpeak || !activeCard.dataset.spokenWord?.trim();
        setSide(false);
        if (focus) flipButton.focus();
    }

    function updateDue() {
        clearTimeout(refreshTimer);
        let next = Infinity;
        const now = Date.now();
        for (const card of cards) next = Math.min(next, dueAt(card));
        dueButton.hidden = next > now;
        const nextReview = find('[data-deck-next-review]');
        if (dueButton.hidden) {
            const date = new Date(next).toLocaleString(document.documentElement.lang, {
                month: 'short', day: 'numeric', hour: 'numeric', minute: '2-digit'
            });
            nextReview.textContent = uiText('Next review: ', 'Lần ôn tiếp theo: ') + date;
            refreshTimer = setTimeout(updateDue, Math.min(next - now, 2_147_483_647));
        } else {
            nextReview.textContent = uiText('Cards are ready to review again.', 'Có thẻ đến hạn ôn lại.');
        }
    }

    function start(reviewedCards, focus = false) {
        clearTimeout(refreshTimer);
        clearAudio();
        queue = reviewedCards;
        position = 0;
        render(focus);
    }

    flipButton.addEventListener('click', () => setSide(!showingBack));
    find('.deck-list').addEventListener('click', () => setSide(!showingBack));
    rating.addEventListener('click', event => {
        const button = event.target.closest('[data-rating]');
        if (!button || !activeCard || !showingBack) return;
        const id = activeCard.dataset.cardId;
        if (id) {
            schedule = {...schedule, ...readSchedule(), [id]: Date.now() + intervals[button.dataset.rating]};
            if (storageKey) {
                try { localStorage.setItem(storageKey, JSON.stringify(schedule)); } catch {}
            }
        }
        clearAudio();
        position++;
        render(true);
    });
    restart.addEventListener('click', () => start(cards, true));
    dueButton.addEventListener('click', () => start(dueCards(), true));
    soundButton.addEventListener('click', () => {
        clearAudio();
        const speech = new SpeechSynthesisUtterance(activeCard.dataset.spokenWord);
        speech.lang = 'en-US';
        speech.onerror = ({error}) => {
            if (error === 'canceled' || error === 'interrupted') return;
            feedback.textContent = uiText('Pronunciation is unavailable.', 'Chưa thể phát âm từ này.');
            feedback.hidden = false;
        };
        window.speechSynthesis.speak(speech);
    });
    window.addEventListener('pagehide', () => {
        clearTimeout(refreshTimer);
        clearAudio();
    });
    window.addEventListener('pageshow', event => {
        if (event.persisted && !activeCard) updateDue();
    });
    deck.hidden = false;
    start(dueCards());
})();
