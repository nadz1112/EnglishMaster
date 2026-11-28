(() => {
    const sidebar = [...document.querySelectorAll('.course-study [data-skill]')];
    const tabs = [...document.querySelectorAll('[data-study-tab]')];
    const units = [...document.querySelectorAll('.study-unit')];
    const defaultUnit = units.find(unit => unit.open);

    function activate(buttons, selected) {
        for (const button of buttons) {
            const active = button === selected;
            button.classList.toggle('is-active', active);
            button.setAttribute('aria-pressed', String(active));
        }
    }

    function show(tabName, skill = 'all') {
        activate(tabs, tabs.find(tab => tab.dataset.studyTab === tabName));
        activate(sidebar, sidebar.find(button => button.dataset.skill === (tabName === 'tests' ? 'tests' : skill)));
        for (const tab of tabs) {
            document.getElementById(tab.getAttribute('aria-controls')).hidden = tab.dataset.studyTab !== tabName;
        }
        if (tabName !== 'units') return;

        let visible = 0;
        for (const unit of units) {
            const matches = skill === 'all' || unit.dataset.skills.split(' ').includes(skill);
            unit.hidden = !matches;
            unit.open = matches && (skill !== 'all' || unit === defaultUnit);
            if (matches) visible++;
            unit.querySelector('.study-overview').hidden = skill !== 'all';
            for (const row of unit.querySelectorAll('[data-section]')) {
                row.hidden = skill !== 'all' && row.dataset.section !== skill;
            }
        }
        document.getElementById('study-no-units').hidden = visible > 0;
    }

    for (const tab of tabs) tab.addEventListener('click', () => show(tab.dataset.studyTab));
    for (const button of sidebar) {
        button.addEventListener('click', () => {
            const {skill} = button.dataset;
            show(skill === 'tests' ? 'tests' : 'units', skill);
            if (matchMedia('(max-width: 760px)').matches) {
                document.querySelector('.menu-toggle[aria-expanded="true"]')?.click();
            }
        });
    }

    document.getElementById('study-no-resources').hidden = Boolean(document.querySelector('.study-resource-group'));
    if (window.location.hash === '#study-tests') show('tests');
})();
