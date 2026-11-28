(() => {
    const form = document.querySelector('[data-course-filters], #explore-filters');
    const sidebar = document.getElementById('teacher-sidebar');
    const toggle = document.querySelector('.menu-toggle');
    const profile = document.querySelector('.teacher-profile');

    form?.addEventListener('change', event => {
        if (event.target.matches('select')) form.requestSubmit();
    });

    function openSidebar(open) {
        sidebar.classList.toggle('is-open', open);
        toggle.setAttribute('aria-expanded', String(open));
    }

    toggle.addEventListener('click', () => openSidebar(!sidebar.classList.contains('is-open')));
    document.addEventListener('click', event => {
        const trigger = event.target.closest('[data-dialog]');
        if (trigger) {
            const dialog = document.getElementById(trigger.dataset.dialog);
            dialog?.showModal();
            if (profile) profile.open = false;
        }
        if (profile && !profile.contains(event.target)) profile.open = false;
        if (!sidebar.contains(event.target) && !toggle.contains(event.target)) openSidebar(false);
    });
    document.addEventListener('keydown', event => {
        if (event.key === 'Escape' && sidebar.classList.contains('is-open')) {
            openSidebar(false);
            toggle.focus();
        }
    });

    for (const image of document.querySelectorAll('img[data-fallback]')) {
        const showFallback = () => {
            if (image.getAttribute('src') !== image.dataset.fallback) image.src = image.dataset.fallback;
        };
        image.addEventListener('error', showFallback);
        if (image.complete && !image.naturalWidth) showFallback();
    }
})();
