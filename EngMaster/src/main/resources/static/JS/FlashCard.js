document.querySelectorAll('.deck-card').forEach(card => {
    const front = card.querySelector('[data-face="front"]');
    const back = card.querySelector('[data-face="back"]');
    const hint = card.querySelector('.deck-hint');

    card.addEventListener('click', () => {
        const showingBack = back.hidden;
        front.hidden = showingBack;
        back.hidden = !showingBack;
        card.setAttribute('aria-pressed', String(showingBack));
        hint.textContent = showingBack ? 'Lật về mặt trước' : 'Lật thẻ để xem nghĩa';
    });
});
