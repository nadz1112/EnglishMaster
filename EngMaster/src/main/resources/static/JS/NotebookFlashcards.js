(() => {
    const manager = document.getElementById('notebook-card-manager');
    const dialog = document.getElementById('notebook-card-dialog');
    const form = dialog.querySelector('[data-card-form]');
    const formError = form.querySelector('[data-card-form-error]');
    const listError = manager.querySelector('[data-card-list-error]');
    const save = form.querySelector('[type="submit"]');
    const cancel = form.querySelector('[data-card-cancel]');
    let editedCard;

    const target = window.location.hash.slice(1);
    if (target === manager.id || target.startsWith('notebook-card-')) {
        manager.open = true;
        document.getElementById(target)?.scrollIntoView({block: 'nearest'});
    }

    function errorMessage(status) {
        switch (status) {
            case 400: return uiText('Enter a word and a meaning within the allowed length.', 'Hãy nhập từ và nghĩa trong giới hạn cho phép.');
            case 401: return uiText('Sign in again to manage your flashcards.', 'Hãy đăng nhập lại để quản lý flashcard.');
            case 404: return uiText('This flashcard is no longer in your notebook.', 'Flashcard này không còn trong sổ tay của bạn.');
            case 409: return uiText('That word already has a flashcard in your notebook.', 'Từ này đã có flashcard trong sổ tay.');
            default: return uiText('Could not save the change. Try again.', 'Không lưu được thay đổi. Hãy thử lại.');
        }
    }

    function showError(element, message) {
        element.textContent = message;
        element.hidden = false;
    }

    function openEditor(card) {
        editedCard = card;
        const data = card?.dataset;
        form.reset();
        form.elements.word.value = data?.word ?? '';
        form.elements.meaningVi.value = data?.meaning ?? '';
        form.elements.ipa.value = data?.ipa ?? '';
        form.elements.exampleEn.value = data?.example ?? '';
        formError.hidden = true;
        dialog.querySelector('h2').textContent = card
            ? uiText('Edit flashcard', 'Sửa flashcard') : uiText('Add flashcard', 'Thêm flashcard');
        dialog.showModal();
    }

    function resetReview(id) {
        try {
            const key = 'engmaster.flashcards.' + manager.dataset.reviewKey;
            const dueDates = JSON.parse(localStorage.getItem(key));
            if (dueDates && Object.hasOwn(dueDates, id)) {
                delete dueDates[id];
                localStorage.setItem(key, JSON.stringify(dueDates));
            }
        } catch {
            // Editing the notebook still works when browser storage is unavailable.
        }
    }

    function reload(id) {
        history.replaceState(null, '', id ? '#notebook-card-' + id : '#' + manager.id);
        window.location.reload();
    }

    document.querySelector('[data-card-add]').addEventListener('click', () => openEditor());
    cancel.addEventListener('click', () => dialog.close());
    dialog.addEventListener('cancel', event => {
        if (save.disabled) event.preventDefault();
    });

    form.addEventListener('submit', async event => {
        event.preventDefault();
        if (save.disabled) return;
        const id = editedCard?.dataset.cardId;
        const url = manager.dataset.flashcardsUrl + (id ? '/' + encodeURIComponent(id) : '');
        const body = Object.fromEntries(new FormData(form));
        save.disabled = cancel.disabled = true;
        formError.hidden = true;
        try {
            const response = await fetch(url, {
                method: id ? 'PUT' : 'POST',
                headers: {'Content-Type': 'application/json'},
                body: JSON.stringify(body)
            });
            if (!response.ok) throw new Error(errorMessage(response.status));
            const card = await response.json();
            if (id) resetReview(id);
            reload(card.id);
        } catch (error) {
            showError(formError, error instanceof TypeError ? errorMessage() : error.message);
        } finally {
            save.disabled = cancel.disabled = false;
        }
    });

    manager.addEventListener('click', async event => {
        const action = event.target.closest('[data-card-edit], [data-card-delete]');
        if (!action) return;
        const card = action.closest('[data-card-id]');
        if (action.hasAttribute('data-card-edit')) {
            openEditor(card);
            return;
        }
        if (action.disabled || !confirm(uiText('Delete this flashcard from your notebook?', 'Xóa flashcard này khỏi sổ tay?'))) return;
        const id = card.dataset.cardId;
        const edit = card.querySelector('[data-card-edit]');
        action.disabled = edit.disabled = true;
        listError.hidden = true;
        try {
            const response = await fetch(manager.dataset.notebookUrl + '/' + encodeURIComponent(id), {method: 'DELETE'});
            if (!response.ok) throw new Error(errorMessage(response.status));
            resetReview(id);
            reload();
        } catch (error) {
            showError(listError, error instanceof TypeError ? errorMessage() : error.message);
        } finally {
            action.disabled = edit.disabled = false;
        }
    });
})();
