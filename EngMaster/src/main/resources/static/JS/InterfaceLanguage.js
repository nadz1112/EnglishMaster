function uiText(english, vietnamese) {
    return document.documentElement.lang === 'en' ? english : vietnamese;
}

document.addEventListener('click', event => {
    const link = event.target.closest('.ui-language-switch');
    if (link) link.hash = window.location.hash;
});
