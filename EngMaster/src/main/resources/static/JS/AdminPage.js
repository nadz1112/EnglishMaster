(() => {
    const panel = document.querySelector('[data-applications-url]');
    if (!panel) return;
    const rows = panel.querySelector('#applications-table');
    const status = panel.querySelector('[data-application-status]');
    const dialog = panel.querySelector('[data-application-dialog]');
    const details = panel.querySelector('[data-application-details]');
    const download = panel.querySelector('[data-download-cv]');
    let selected;

    function showDetails(application) {
        selected = application;
        details.replaceChildren();
        for (const [label, value] of [
            ['Name', application.fullName], ['Email', application.email], ['Phone', application.phone],
            ['Education', application.degree], ['Experience', application.experience + ' years'],
            ['Specialization', application.specialization], ['Certifications', application.certifications],
            ['Cover Letter', application.coverLetter]
        ]) {
            const term = document.createElement('dt');
            const description = document.createElement('dd');
            term.textContent = label;
            description.textContent = value || '—';
            details.append(term, description);
        }
        download.hidden = !application.cvFile;
        dialog.showModal();
    }

    download.addEventListener('click', () => {
        if (!selected?.cvFile) return;
        const base64 = selected.cvFile.replace(/^data:application\/pdf;base64,/, '');
        const bytes = Uint8Array.from(atob(base64), char => char.charCodeAt(0));
        const url = URL.createObjectURL(new Blob([bytes], {type: 'application/pdf'}));
        const link = document.createElement('a');
        link.href = url;
        link.download = (selected.fullName?.replace(/[^\p{L}\p{N} _-]/gu, '') || 'Applicant') + '_CV.pdf';
        link.click();
        setTimeout(() => URL.revokeObjectURL(url), 1000);
    });

    async function update(application, action, button) {
        const approve = action === 'approve';
        if (!approve && !confirm('Decline this instructor application?')) return;
        button.disabled = true;
        try {
            const url = approve ? panel.dataset.acceptUrl : panel.dataset.declineUrl;
            const result = await fetch(url + '/' + encodeURIComponent(application.id), {method: approve ? 'POST' : 'DELETE'});
            if (!result.ok) throw new Error();
            location.reload();
        } catch {
            status.hidden = false;
            status.dataset.error = 'true';
            status.textContent = 'Unable to update this application. Please try again.';
            button.disabled = false;
        }
    }

    function action(label, variant, icon, listener) {
        const button = document.createElement('button');
        button.type = 'button';
        button.className = 'admin-action ' + variant;
        button.setAttribute('aria-label', label);
        button.title = label;
        const symbol = document.createElement('i');
        symbol.className = 'fa-solid ' + icon;
        symbol.setAttribute('aria-hidden', 'true');
        button.append(symbol);
        button.addEventListener('click', () => listener(button));
        return button;
    }

    async function loadApplications() {
        try {
            const result = await fetch(panel.dataset.applicationsUrl, {cache: 'no-store'});
            if (!result.ok) throw new Error();
            const applications = await result.json();
            for (const application of applications) {
                const row = rows.insertRow();
                for (const value of [application.fullName, [application.email, application.phone].filter(Boolean).join(' / '),
                    application.degree, application.experience + ' years', application.specialization]) {
                    row.insertCell().textContent = value || '—';
                }
                const actions = document.createElement('div');
                actions.className = 'admin-actions';
                actions.append(action('View details', '', 'fa-eye', () => showDetails(application)),
                    action('Approve request', 'edit', 'fa-check', button => update(application, 'approve', button)),
                    action('Decline request', 'danger', 'fa-trash', button => update(application, 'decline', button)));
                row.insertCell().append(actions);
            }
            status.hidden = applications.length > 0;
            status.textContent = 'No pending instructor applications.';
        } catch {
            status.dataset.error = 'true';
            status.textContent = 'Unable to load applications. Please try again.';
        }
    }
    loadApplications();
})();
