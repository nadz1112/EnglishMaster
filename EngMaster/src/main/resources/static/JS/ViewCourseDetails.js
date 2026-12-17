(() => {
    const tabs = [...document.querySelectorAll('[data-preview-tab]')];
    const skills = [...document.querySelectorAll('[data-skill]')];
    const units = [...document.querySelectorAll('.preview-unit')];
    const expand = document.getElementById('preview-expand');
    const noUnits = document.getElementById('preview-no-units');
    const unitHeading = document.getElementById('preview-unit-heading');
    const headingLabel = document.getElementById('unit-heading-label');
    const unitList = document.getElementById('preview-units');
    const tests = document.getElementById('preview-tests');
    const toggle = document.querySelector('.menu-toggle');

    function showPanel(panel) {
        for (const tab of tabs) {
            const active = tab.dataset.previewTab === panel;
            tab.classList.toggle('is-active', active);
            tab.setAttribute('aria-pressed', String(active));
            document.getElementById('preview-' + tab.dataset.previewTab).hidden = !active;
        }
    }

    function visibleUnits() {
        return units.filter(unit => !unit.hidden);
    }

    function updateExpand() {
        if (!expand) return;
        const shown = visibleUnits();
        expand.hidden = shown.length === 0;
        expand.textContent = shown.every(unit => unit.open) ? uiText("Collapse all", "Thu gọn tất cả") : uiText("Expand all", "Mở rộng tất cả");
    }

    for (const tab of tabs) tab.addEventListener('click', () => showPanel(tab.dataset.previewTab));
    for (const button of skills) {
        button.addEventListener('click', () => {
            const skill = button.dataset.skill;
            for (const item of skills) {
                const active = item === button;
                item.classList.toggle('is-active', active);
                item.setAttribute('aria-pressed', String(active));
            }
            const showTests = skill === 'tests';
            unitHeading.hidden = unitList.hidden = showTests;
            tests.hidden = !showTests;
            for (const unit of units) {
                unit.hidden = skill !== 'all' && !(unit.dataset.skills || '').split(' ').includes(skill);
            }
            headingLabel.textContent = skill === 'all' ? uiText("Unit list", "Danh sách Unit") : uiText("Units with ", "Unit có phần ") + button.textContent.trim();
            noUnits.hidden = showTests || visibleUnits().length > 0;
            updateExpand();
            showPanel('content');
            if (toggle.getAttribute('aria-expanded') === 'true') {
                toggle.click();
                toggle.focus();
            }
        });
    }
    for (const unit of units) unit.addEventListener('toggle', updateExpand);
    expand?.addEventListener('click', () => {
        const shown = visibleUnits();
        const open = shown.some(unit => !unit.open);
        for (const unit of shown) unit.open = open;
        updateExpand();
    });
})();
