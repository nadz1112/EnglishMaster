(() => {
    const form = document.getElementById('lecturer-form');
    const cv = document.getElementById('cv');
    const cvName = document.getElementById('cv-name');
    const coverLetter = document.getElementById('cover-letter');
    const coverCount = document.getElementById('cover-count');
    const message = document.getElementById('application-message');
    const submit = document.getElementById('submitBtt');
    const defaultUploadLabel = cvName.textContent;

    function updateCoverCount() {
        coverCount.textContent = coverLetter.value.length + ' / ' + coverLetter.maxLength;
    }

    function updateUpload() {
        const file = cv.files[0];
        cvName.textContent = file ? file.name : defaultUploadLabel;
        let error = '';
        if (file && !(file.type === 'application/pdf' || /\.pdf$/i.test(file.name))) error = 'Choose a PDF file.';
        else if (file && file.size > 10 * 1024 * 1024) error = 'The PDF must be 10 MB or smaller.';
        cv.setCustomValidity(error);
        if (error) cv.reportValidity();
    }

    function showMessage(text, success) {
        message.textContent = text;
        message.dataset.result = success ? 'success' : 'error';
        message.hidden = false;
    }

    coverLetter.addEventListener('input', updateCoverCount);
    cv.addEventListener('change', updateUpload);
    form.addEventListener('submit', async event => {
        event.preventDefault();
        submit.disabled = true;
        message.hidden = true;
        try {
            const response = await fetch(form.action, {method: 'POST', body: new FormData(form)});
            const plainText = response.headers.get('content-type')?.startsWith('text/plain');
            const text = plainText ? await response.text() : '';
            if (!response.ok) {
                showMessage(text || (response.status === 401
                    ? 'Sign in again to submit your application.'
                    : 'Unable to submit your application. Please try again.'), false);
                return;
            }
            form.reset();
            updateUpload();
            updateCoverCount();
            showMessage(text || 'Your application has been submitted.', true);
        } catch {
            showMessage('Unable to submit your application. Please try again.', false);
        } finally {
            submit.disabled = false;
        }
    });

    updateUpload();
    updateCoverCount();
})();
