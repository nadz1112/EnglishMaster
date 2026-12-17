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
    const detailMessage = dialog.querySelector('[data-account-detail-message]');
    const statusLabels = {active: uiText("Active", "Hoạt động"), pending: uiText("Pending", "Chờ duyệt"), locked: uiText("Locked", "Đã khóa")};
    let detailRequest;
    dialog.addEventListener('close', () => {
        if (!dialog.open) detailRequest?.abort();
    });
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

    function sortBy(key, direction) {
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
    }

    panel.querySelectorAll('[data-sort]').forEach(button => {
        button.addEventListener('click', () => {
            const column = button.closest('th');
            const direction = column.getAttribute('aria-sort') === 'ascending' ? -1 : 1;
            panel.querySelector('[aria-sort]')?.removeAttribute('aria-sort');
            column.setAttribute('aria-sort', direction === 1 ? 'ascending' : 'descending');
            sortBy(button.dataset.sort, direction);
        });
    });

    function showForm(row) {
        editingId = row?.dataset.id;
        title.textContent = editingId ? uiText("Edit Account", "Sửa tài khoản") : uiText("Add Account", "Thêm tài khoản");
        details.hidden = true;
        detailMessage.hidden = true;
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

    function accountUrl(row) {
        return panel.dataset.accountsUrl + '/' + encodeURIComponent(row.dataset.id);
    }

    async function showDetails(row) {
        detailRequest?.abort();
        detailRequest = new AbortController();
        const {signal} = detailRequest;
        title.textContent = uiText("Account Details", "Chi tiết tài khoản");
        form.hidden = true;
        details.hidden = true;
        detailMessage.textContent = uiText("Loading account details…", "Đang tải thông tin tài khoản…");
        detailMessage.hidden = false;
        dialog.showModal();

        try {
            const response = await fetch(accountUrl(row), {signal});
            if (!response.ok) throw new Error(uiText("Unable to load account details.", "Không thể tải thông tin tài khoản."));
            const account = await response.json();
            if (signal.aborted || !dialog.open) return;

            const items = [
                [uiText("Account ID", "Mã tài khoản"), row.dataset.id], [uiText("Name", "Họ và tên"), account.userName], ['Email', account.email],
                [uiText("Role", "Vai trò"), account.role === 'lecturer' ? uiText("Lecturer", "Giảng viên") : uiText("Learner", "Học viên")],
                [uiText("Status", "Trạng thái"), statusLabels[account.status]],
                [uiText("Joined Date", "Ngày tham gia"), account.joinedAt
                    ? new Date(account.joinedAt).toLocaleDateString(document.documentElement.lang) : null]
            ];
            details.replaceChildren();
            for (const [label, value] of items) {
                const term = document.createElement('dt');
                const description = document.createElement('dd');
                term.textContent = label;
                description.textContent = value || '—';
                details.append(term, description);
            }
            detailMessage.hidden = true;
            details.hidden = false;
        } catch {
            if (!signal.aborted && dialog.open) detailMessage.textContent = uiText("Unable to load account details. Please try again.", "Không thể tải thông tin tài khoản. Hãy thử lại.");
        }
    }

    async function changeLock(row, button) {
        const locked = row.dataset.status !== 'locked';
        const name = row.dataset.name;
        const prompt = locked
            ? uiText("Lock ", "Khóa ") + name + uiText("? Their current sessions will end and they will be unable to sign in.", "? Phiên hiện tại sẽ kết thúc và tài khoản sẽ không thể đăng nhập.")
            : uiText("Unlock ", "Mở khóa ") + name + uiText(" and allow sign-in again?", " và cho phép đăng nhập lại?");
        if (!confirm(prompt)) return;

        button.disabled = true;
        feedback.hidden = true;
        try {
            const response = await fetch(accountUrl(row) + '/lock', {
                method: 'PUT',
                headers: {'Content-Type': 'application/json'},
                body: JSON.stringify({locked})
            });
            if (!response.ok) throw new Error(uiText("Unable to change account access.", "Không thể thay đổi quyền truy cập."));
            const {status} = await response.json();
            row.dataset.status = status;
            const badge = row.querySelector('.account-badge[data-status]');
            badge.dataset.status = status;
            badge.textContent = statusLabels[status];
            badge.title = status === 'pending' ? uiText("Instructor application pending", "Hồ sơ giảng viên đang chờ duyệt") : '';
            const action = status === 'locked' ? uiText("Unlock account", "Mở khóa tài khoản") : uiText("Lock account", "Khóa tài khoản");
            button.setAttribute('aria-label', action);
            button.title = action;
            button.querySelector('i').className = 'fa-solid ' + (status === 'locked' ? 'fa-lock-open' : 'fa-lock');
            const sort = panel.querySelector('th[aria-sort] [data-sort="status"]');
            if (sort) {
                const direction = sort.closest('th').getAttribute('aria-sort') === 'ascending' ? 1 : -1;
                sortBy('status', direction);
            }
            filter();
            feedback.textContent = status === 'locked' ? name + uiText(" was locked.", " đã bị khóa.") : name + uiText(" was unlocked.", " đã được mở khóa.");
            feedback.hidden = false;
        } catch {
            feedback.textContent = uiText("Unable to change account access. Please try again.", "Không thể thay đổi quyền truy cập. Hãy thử lại.");
            feedback.hidden = false;
        } finally {
            const restoreFocus = document.activeElement === document.body || document.activeElement === button;
            button.disabled = false;
            if (restoreFocus) (row.hidden ? statusFilter : button).focus();
        }
    }

    async function deleteAccount(row, button) {
        if (!confirm(uiText("Delete ", "Xóa ") + row.dataset.name + uiText(" and the data linked to this account?", " và toàn bộ dữ liệu liên quan tới tài khoản này?"))) return;
        button.disabled = true;
        feedback.hidden = true;
        try {
            const result = await fetch(panel.dataset.deleteUrl + '/' + encodeURIComponent(row.dataset.id), {method: 'DELETE'});
            if (!result.ok) throw new Error(uiText("Unable to delete this account.", "Không thể xóa tài khoản này."));
            location.reload();
        } catch {
            feedback.textContent = uiText("Unable to delete this account. Please try again.", "Không thể xóa tài khoản này. Hãy thử lại.");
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
            case 'lock': changeLock(row, button); break;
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
                    ? message : uiText("Unable to save this account.", "Không thể lưu tài khoản này."));
            }
            location.reload();
        } catch (error) {
            dialogFeedback.textContent = error.message || uiText("Unable to save this account.", "Không thể lưu tài khoản này.");
            dialogFeedback.hidden = false;
            save.disabled = false;
        }
    });
})();
