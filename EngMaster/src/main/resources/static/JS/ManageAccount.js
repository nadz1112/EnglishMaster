(() => {
    const menu = document.querySelector('[data-admin-menu]');
    const sidebar = document.getElementById('admin-sidebar');
    const setMenu = open => {
        sidebar.classList.toggle('is-open', open);
        menu.setAttribute('aria-expanded', String(open));
    };
    menu.addEventListener('click', () => setMenu(!sidebar.classList.contains('is-open')));
    document.addEventListener('click', event => {
        if (!sidebar.contains(event.target) && !menu.contains(event.target)) setMenu(false);
    });
    document.addEventListener('keydown', event => {
        if (event.key === 'Escape' && sidebar.classList.contains('is-open')) {
            setMenu(false);
            menu.focus();
        }
    });
    document.querySelectorAll('[data-dialog-close]').forEach(button => {
        button.addEventListener('click', () => button.closest('dialog').close());
    });

    const panel = document.querySelector('[data-accounts-url]');
    if (!panel) return;

    const search = panel.querySelector('[data-account-search]');
    const roleFilter = panel.querySelector('[data-account-role]');
    const statusFilter = panel.querySelector('[data-account-status]');
    const tableBody = panel.querySelector('[data-account-rows]');
    const rows = [...tableBody.rows];
    const empty = panel.querySelector('[data-account-empty]');
    const feedback = panel.querySelector('[data-account-feedback]');
    const dialog = document.querySelector('[data-account-dialog]');
    const title = dialog.querySelector('h2');
    const form = dialog.querySelector('[data-account-form]');
    const fields = form.elements;
    const details = dialog.querySelector('[data-account-details]');
    const passwordField = dialog.querySelector('[data-password-field]');
    const dialogFeedback = dialog.querySelector('[data-dialog-feedback]');
    const save = form.querySelector('button[type="submit"]');
    let editingId;

    function filter() {
        const term = search.value.trim().toLowerCase();
        let matches = 0;
        for (const row of rows) {
            const {name, email, role, status} = row.dataset;
            const visible = (!roleFilter.value || role === roleFilter.value)
                && (!statusFilter.value || status === statusFilter.value)
                && [name, email].some(value => (value ?? '').toLowerCase().includes(term));
            row.hidden = !visible;
            if (visible) matches++;
        }
        empty.hidden = matches > 0;
    }
    search.addEventListener('input', filter);
    roleFilter.addEventListener('change', filter);
    statusFilter.addEventListener('change', filter);

    panel.querySelectorAll('[data-sort]').forEach(button => {
        button.addEventListener('click', () => {
            const column = button.closest('th');
            const direction = column.getAttribute('aria-sort') === 'ascending' ? -1 : 1;
            panel.querySelector('[aria-sort]')?.removeAttribute('aria-sort');
            column.setAttribute('aria-sort', direction === 1 ? 'ascending' : 'descending');
            const key = button.dataset.sort;
            rows.sort((first, second) => {
                const left = first.dataset[key] ?? '';
                const right = second.dataset[key] ?? '';
                if (key === 'joined') {
                    if (!left || !right) return Number(!left) - Number(!right);
                    return direction * (Number(left) - Number(right));
                }
                return direction * left.localeCompare(right, undefined, {sensitivity: 'base'});
            });
            tableBody.append(...rows);
        });
    });

    function showForm(row) {
        editingId = row?.dataset.id;
        title.textContent = editingId ? 'Edit Account' : 'Add Account';
        details.hidden = true;
        form.hidden = false;
        form.reset();
        dialogFeedback.hidden = true;
        passwordField.hidden = Boolean(editingId);
        fields.password.required = !editingId;
        fields.password.disabled = Boolean(editingId);
        if (row) {
            fields.userName.value = row.dataset.name ?? '';
            fields.email.value = row.dataset.email ?? '';
            fields.role.value = row.dataset.role;
        }
        dialog.showModal();
    }

    function showDetails(row) {
        title.textContent = 'Account Details';
        form.hidden = true;
        details.replaceChildren();
        const items = [
            ['Name', row.dataset.name], ['Email', row.dataset.email],
            ['Role', row.querySelector('[data-role]').textContent.trim()],
            ['Status', row.querySelector('[data-status]').textContent.trim()],
            ['Joined Date', row.querySelector('.account-date').textContent]
        ];
        for (const [label, value] of items) {
            const term = document.createElement('dt');
            const description = document.createElement('dd');
            term.textContent = label;
            description.textContent = value || '—';
            details.append(term, description);
        }
        details.hidden = false;
        dialog.showModal();
    }

    async function deleteAccount(row, button) {
        if (!confirm('Delete ' + row.dataset.name + ' and the data linked to this account?')) return;
        button.disabled = true;
        feedback.hidden = true;
        try {
            const result = await fetch(panel.dataset.deleteUrl + '/' + encodeURIComponent(row.dataset.id), {method: 'DELETE'});
            if (!result.ok) throw new Error('Unable to delete this account.');
            location.reload();
        } catch {
            feedback.textContent = 'Unable to delete this account. Please try again.';
            feedback.hidden = false;
            button.disabled = false;
        }
    }

    panel.querySelector('[data-account-add]').addEventListener('click', () => showForm());
    tableBody.addEventListener('click', event => {
        const button = event.target.closest('[data-account-action]');
        if (!button) return;
        const row = button.closest('tr');
        switch (button.dataset.accountAction) {
            case 'view': showDetails(row); break;
            case 'edit': showForm(row); break;
            case 'delete': deleteAccount(row, button); break;
        }
    });
    form.addEventListener('submit', async event => {
        event.preventDefault();
        save.disabled = true;
        dialogFeedback.hidden = true;
        const url = panel.dataset.accountsUrl + (editingId ? '/' + encodeURIComponent(editingId) : '');
        try {
            const result = await fetch(url, {
                method: editingId ? 'PUT' : 'POST',
                headers: {'Content-Type': 'application/json'},
                body: JSON.stringify(Object.fromEntries(new FormData(form)))
            });
            if (!result.ok) {
                const message = await result.text();
                throw new Error(result.headers.get('content-type')?.startsWith('text/plain') && message
                    ? message : 'Unable to save this account.');
            }
            location.reload();
        } catch (error) {
            dialogFeedback.textContent = error.message || 'Unable to save this account.';
            dialogFeedback.hidden = false;
            save.disabled = false;
        }
    });
})();
