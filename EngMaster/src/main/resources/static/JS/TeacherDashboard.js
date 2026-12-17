const featureSearch = document.querySelector('#feature-search');
const featureCards = [...document.querySelectorAll('.feature-card')];
const featureEmpty = document.querySelector('#feature-empty');
const sidebar = document.querySelector('#teacher-sidebar');
const menuToggle = document.querySelector('.menu-toggle');
const profile = document.querySelector('.teacher-profile');

featureSearch.addEventListener('input', () => {
    const term = featureSearch.value.trim().toLowerCase();
    for (const card of featureCards) {
        card.hidden = !card.textContent.toLowerCase().includes(term);
    }
    featureEmpty.hidden = featureCards.some(card => !card.hidden);
});

function setSidebar(open) {
    sidebar.classList.toggle('is-open', open);
    menuToggle.setAttribute('aria-expanded', String(open));
}

menuToggle.addEventListener('click', () => setSidebar(!sidebar.classList.contains('is-open')));

document.addEventListener('click', event => {
    const trigger = event.target.closest('[data-dialog]');
    if (trigger) {
        const dialog = document.getElementById(trigger.dataset.dialog);
        dialog.showModal();
        if (profile.contains(trigger)) {
            profile.open = false;
        }
    }
    if (!profile.contains(event.target)) {
        profile.open = false;
    }
    if ((event.target.closest('.teacher-nav a') || !sidebar.contains(event.target))
            && !menuToggle.contains(event.target)) {
        setSidebar(false);
    }
});

for (const dialog of document.querySelectorAll('.teacher-dialog')) {
    dialog.addEventListener('click', event => {
        if (event.target !== dialog) return;
        const bounds = dialog.getBoundingClientRect();
        if (event.clientX < bounds.left || event.clientX > bounds.right
            || event.clientY < bounds.top || event.clientY > bounds.bottom) {
            dialog.close();
        }
    });
}

for (const period of document.querySelectorAll('.period-form select')) {
    period.addEventListener('change', () => period.form.requestSubmit());
}

const relativeTime = new Intl.RelativeTimeFormat(document.documentElement.lang, {numeric: 'auto'});
for (const time of document.querySelectorAll('.activity-list time[datetime]')) {
    const minutesAgo = Math.floor((Date.now() - Date.parse(time.dateTime)) / 60000);
    if (minutesAgo >= 0 && minutesAgo < 60) {
        time.textContent = relativeTime.format(-minutesAgo, 'minute');
    } else if (minutesAgo >= 60 && minutesAgo < 1440) {
        time.textContent = relativeTime.format(-Math.floor(minutesAgo / 60), 'hour');
    } else if (minutesAgo >= 1440 && minutesAgo < 10080) {
        time.textContent = relativeTime.format(-Math.floor(minutesAgo / 1440), 'day');
    }
}
