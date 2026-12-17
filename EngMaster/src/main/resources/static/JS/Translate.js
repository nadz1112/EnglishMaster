(() => {
    const byId = id => document.getElementById(id);
    const workspace = document.querySelector('.translate-workspace');
    const form = byId('translate-form');
    const input = byId('source-text');
    const source = byId('source-language');
    const target = byId('target-language');
    const output = byId('translated-text');
    const status = byId('translate-status');
    const microphone = byId('microphone');
    const speechRate = byId('speech-rate');
    const saveHistory = byId('save-history');
    const Recognition = window.SpeechRecognition || window.webkitSpeechRecognition;
    const historyKey = 'engmaster.translate.' + workspace.dataset.userId;
    const maxLength = input.maxLength;
    let latestRequest;
    let speechTurn;
    let readingImage = false;
    let sourceRevision = 0;
    let speaking = 0;
    let ocrLibrary;
    let translation = '';
    let preferences = {history: [], save: true, rate: '1'};

    try {
        const saved = JSON.parse(localStorage.getItem(historyKey));
        if (Array.isArray(saved?.history)) preferences = saved;
    } catch {
        // Storage can be blocked by the browser.
    }
    speechRate.value = preferences.rate;
    saveHistory.checked = preferences.save;

    function persist() {
        try { localStorage.setItem(historyKey, JSON.stringify(preferences)); } catch {
            // The current session can still use history.
        }
    }

    function feedback(message = '', error = false) {
        status.textContent = message;
        status.classList.toggle('is-error', error);
    }

    function language(select) {
        return select.selectedOptions[0];
    }

    function refresh() {
        byId('source-code').textContent = source.value.split('-')[0].toUpperCase();
        byId('target-code').textContent = target.value.split('-')[0].toUpperCase();
        input.lang = language(source).dataset.speech;
        output.lang = language(target).dataset.speech;
        byId('source-turn').textContent = language(source).textContent;
        byId('target-turn').textContent = language(target).textContent;
        byId('character-count').textContent = input.value.length + ' / ' + maxLength;
        const hasInput = Boolean(input.value.trim());
        const canSpeak = 'speechSynthesis' in window && 'SpeechSynthesisUtterance' in window;
        byId('clear-text').hidden = input.value.length === 0;
        byId('translate-button').disabled = !hasInput || Boolean(latestRequest) || Boolean(speechTurn);
        byId('translate-button').textContent = latestRequest ? uiText("Translating…", "Đang dịch…") : uiText("Translate", "Dịch");
        byId('speak-source').disabled = !hasInput || !canSpeak || Boolean(speechTurn);
        byId('speak-result').disabled = !translation || !canSpeak || Boolean(speechTurn);
        byId('copy-result').disabled = !translation;
        byId('share-result').disabled = !translation;
        microphone.setAttribute('aria-pressed', String(Boolean(speechTurn)));
        byId('voice-label').textContent = speechTurn ? uiText("Press to stop", "Bấm để dừng") : uiText("Speak to translate", "Nói để dịch");
        output.textContent = translation;
        output.hidden = !translation;
        byId('translated-placeholder').hidden = Boolean(translation);
    }

    function stopSpeaking() {
        speaking++;
        window.speechSynthesis?.cancel();
    }

    function invalidate() {
        sourceRevision++;
        latestRequest?.abort();
        latestRequest = null;
        translation = '';
        stopSpeaking();
        feedback();
        refresh();
    }

    function setInput(text) {
        input.value = limit(text);
        invalidate();
    }

    function limit(text) {
        return text.slice(0, maxLength).replace(/[\uD800-\uDBFF]$/, '');
    }

    async function translate(readResult = false) {
        const text = input.value.trim();
        if (!text || latestRequest || speechTurn) return;
        const from = source.value;
        const to = target.value;
        const request = new AbortController();
        const timeout = setTimeout(() => request.abort('timeout'), 32000);
        latestRequest = request;
        stopSpeaking();
        feedback(uiText("Translating…", "Đang dịch…"));
        refresh();
        try {
            const response = await fetch(workspace.dataset.endpoint, {
                method: 'POST', headers: {'Content-Type': 'application/json'}, signal: request.signal,
                body: JSON.stringify({text, source: from, target: to})
            });
            const body = await response.json();
            if (latestRequest !== request) return;
            if (!response.ok || typeof body.translation !== 'string' || !body.translation.trim()) {
                feedback(body.message || uiText("No translation was returned. Try again.", "Không nhận được bản dịch. Hãy thử lại."), true);
                return;
            }
            translation = body.translation;
            feedback();
            if (saveHistory.checked && from !== to) remember(text, from, to);
            if (readResult) speak(translation, target);
        } catch {
            if (latestRequest === request) feedback(uiText("The translation service did not respond. Try again.", "Dịch vụ dịch không phản hồi. Hãy thử lại."), true);
        } finally {
            clearTimeout(timeout);
            if (latestRequest === request) {
                latestRequest = null;
                refresh();
            }
        }
    }

    function speak(text, select) {
        if (!text.trim() || !('speechSynthesis' in window) || !('SpeechSynthesisUtterance' in window)) return;
        stopSpeaking();
        const token = speaking;
        const locale = language(select).dataset.speech;
        const voice = speechSynthesis.getVoices().find(item => item.lang === locale)
            || speechSynthesis.getVoices().find(item => item.lang.split('-')[0] === locale.split('-')[0]);
        const parts = text.match(/[^.!?。！？\n]+[.!?。！？]*|[.!?。！？]+/gu) ?? [text];
        const segments = parts.flatMap(part => part.match(/.{1,215}(?:\s|$)|.{1,215}/gu) ?? []);
        function readNext(index) {
            if (token !== speaking || index >= segments.length) return;
            const speech = new SpeechSynthesisUtterance(segments[index]);
            speech.lang = locale;
            if (voice) speech.voice = voice;
            speech.rate = Number(speechRate.value) || 1;
            speech.onend = () => readNext(index + 1);
            speech.onerror = () => {
                if (token === speaking) feedback(uiText("The browser could not read this text aloud.", "Trình duyệt không đọc được nội dung này."), true);
            };
            speechSynthesis.speak(speech);
        }
        readNext(0);
    }

    function cancelRecognition() {
        if (!speechTurn) return;
        const turn = speechTurn;
        speechTurn = null;
        turn.abort();
    }

    function startRecognition(readResult = false, reverseDirection = false) {
        if (speechTurn) {
            speechTurn.stop();
            return;
        }
        if (!Recognition) {
            feedback(uiText("This browser does not support voice input. You can still type the text.", "Trình duyệt này chưa hỗ trợ nhập bằng giọng nói. Bạn vẫn có thể nhập văn bản."), true);
            return;
        }
        if (reverseDirection) reverse();
        invalidate();
        const turn = new Recognition();
        speechTurn = turn;
        turn.lang = language(source).dataset.speech;
        turn.continuous = !readResult;
        turn.interimResults = true;
        const original = readResult || !input.value.trim() ? '' : input.value.trimEnd() + ' ';
        let finalText = '';
        let failed = false;
        turn.onresult = ({results}) => {
            if (speechTurn !== turn) return;
            const phrases = Array.from(results);
            finalText = phrases.filter(result => result.isFinal).map(result => result[0].transcript).join(' ').trim();
            input.value = limit(original + phrases.map(result => result[0].transcript).join(' ').trim());
            refresh();
        };
        turn.onerror = ({error}) => {
            if (speechTurn !== turn) return;
            failed = true;
            const errors = {
                'not-allowed': uiText("Allow microphone access and try again.", "Hãy cấp quyền micro cho trang này rồi thử lại."),
                'audio-capture': uiText("No microphone was found.", "Không tìm thấy micro."),
                'no-speech': uiText("No speech was detected. Try again.", "Không nhận được lời nói. Hãy thử lại."),
                'network': uiText("Could not connect to the speech recognition service.", "Không kết nối được với dịch vụ nhận giọng nói.")
            };
            feedback(errors[error] || uiText("Could not recognize speech. Try again.", "Không nhận dạng được giọng nói. Hãy thử lại."), true);
        };
        turn.onend = () => {
            if (speechTurn !== turn) return;
            speechTurn = null;
            if (finalText) input.value = limit(original + finalText);
            else input.value = original.trimEnd();
            refresh();
            if (failed) return;
            if (finalText) translate(readResult);
            else feedback(uiText("No speech was detected. Try again.", "Không nhận được lời nói. Hãy thử lại."), true);
        };
        try {
            turn.start();
            feedback(uiText("Listening…", "Đang nghe…"));
        } catch {
            speechTurn = null;
            feedback(uiText("Could not open the microphone. Check access permissions.", "Không mở được micro. Hãy kiểm tra quyền truy cập."), true);
        }
        refresh();
    }

    function reverse() {
        [source.value, target.value] = [target.value, source.value];
    }

    async function copy(text) {
        try {
            await navigator.clipboard.writeText(text);
            feedback(uiText("Copied.", "Đã sao chép."));
        } catch {
            feedback(uiText("The browser blocked copying. You can select and copy the translation manually.", "Trình duyệt không cấp quyền sao chép. Bạn có thể bôi đen bản dịch để sao chép."), true);
        }
    }

    function addIcon(parent, iconClass) {
        const icon = document.createElement('i');
        icon.className = iconClass;
        icon.setAttribute('aria-hidden', 'true');
        parent.append(icon);
    }

    function renderHistory() {
        const containers = [[byId('recent-translation'), preferences.history.slice(0, 1)], [byId('translation-history'), preferences.history]];
        for (const [container, entries] of containers) {
            container.replaceChildren();
            if (!entries.length) {
                const empty = document.createElement('p');
                empty.className = 'history-empty';
                empty.textContent = uiText("No translations yet.", "Chưa có bản dịch nào.");
                container.append(empty);
            }
            for (const entry of entries) {
                const row = document.createElement('div');
                row.className = 'history-row';
                const open = document.createElement('button');
                open.className = 'history-entry';
                open.setAttribute('aria-label', uiText("Reopen translation", "Mở lại bản dịch"));
                const original = document.createElement('span');
                original.textContent = entry.text;
                const translated = document.createElement('span');
                translated.textContent = entry.translation;
                open.append(original);
                addIcon(open, 'fa-solid fa-arrow-right');
                open.append(translated);
                open.addEventListener('click', () => {
                    cancelRecognition();
                    source.value = entry.from;
                    target.value = entry.to;
                    setInput(entry.text);
                    translation = entry.translation;
                    byId('history-dialog').close();
                    refresh();
                });
                const copyButton = document.createElement('button');
                copyButton.className = 'icon-control';
                copyButton.setAttribute('aria-label', uiText("Copy translation", "Sao chép bản dịch"));
                addIcon(copyButton, 'fa-regular fa-copy');
                copyButton.addEventListener('click', () => copy(entry.translation));
                const remove = document.createElement('button');
                remove.className = 'icon-control';
                remove.setAttribute('aria-label', uiText("Remove from history", "Xóa mục lịch sử"));
                addIcon(remove, 'fa-solid fa-xmark');
                remove.addEventListener('click', () => {
                    preferences.history = preferences.history.filter(item => item !== entry);
                    persist();
                    renderHistory();
                });
                row.append(open, copyButton, remove);
                container.append(row);
            }
        }
    }

    function remember(text, from, to) {
        const previous = preferences.history.filter(item => item.text !== text || item.from !== from || item.to !== to);
        preferences.history = [{text, from, to, translation}, ...previous].slice(0, 20);
        persist();
        renderHistory();
    }

    function loadOcr() {
        ocrLibrary ??= new Promise((resolve, reject) => {
            const script = document.createElement('script');
            script.src = 'https://cdn.jsdelivr.net/npm/tesseract.js@6.0.1/dist/tesseract.min.js';
            script.onload = () => resolve(window.Tesseract);
            script.onerror = () => { script.remove(); ocrLibrary = null; reject(new Error('OCR unavailable')); };
            document.head.append(script);
        });
        return ocrLibrary;
    }

    async function readImage(event) {
        const file = event.target.files[0];
        event.target.value = '';
        if (!file || readingImage) return;
        if (file.size > 10 * 1024 * 1024) {
            feedback(uiText("Choose an image smaller than 10 MB.", "Hãy chọn ảnh nhỏ hơn 10 MB."), true);
            return;
        }
        cancelRecognition();
        invalidate();
        const revision = sourceRevision;
        const ocrLanguage = language(source).dataset.ocr;
        readingImage = true;
        byId('camera').disabled = true;
        feedback(uiText("Reading text from the image…", "Đang đọc chữ trong ảnh…"));
        let worker;
        try {
            const engine = await loadOcr();
            worker = await engine.createWorker(ocrLanguage);
            const {data} = await worker.recognize(file);
            if (revision !== sourceRevision) return;
            const text = data.text.trim();
            if (!text) feedback(uiText("Could not read text in the image. Try a clearer image.", "Không đọc được chữ trong ảnh. Hãy thử ảnh rõ hơn."), true);
            else fillImportedText(text);
        } catch {
            if (revision === sourceRevision) feedback(uiText("Could not read the image. Check your connection and try again.", "Không thể đọc ảnh. Hãy kiểm tra kết nối và thử lại."), true);
        } finally {
            readingImage = false;
            byId('camera').disabled = false;
            if (worker) await worker.terminate().catch(() => {});
        }
    }

    function fillImportedText(text) {
        setInput(text);
        if (text.length > maxLength) feedback(uiText("Text was shortened to ", "Văn bản đã được rút xuống ") + maxLength + uiText(" characters.", " ký tự."));
        input.focus();
    }

    input.addEventListener('input', () => { cancelRecognition(); invalidate(); });
    for (const select of [source, target]) {
        select.addEventListener('change', () => { cancelRecognition(); invalidate(); });
    }
    form.addEventListener('submit', event => { event.preventDefault(); translate(); });
    input.addEventListener('keydown', event => {
        if (event.key === 'Enter' && (event.ctrlKey || event.metaKey)) {
            event.preventDefault();
            form.requestSubmit();
        }
    });
    byId('clear-text').addEventListener('click', () => { cancelRecognition(); setInput(''); input.focus(); });
    byId('swap-languages').addEventListener('click', () => {
        const previous = translation;
        const original = input.value;
        cancelRecognition();
        reverse();
        setInput(previous || original);
        translation = previous && previous.length <= maxLength ? original : '';
        refresh();
    });
    byId('speak-source').addEventListener('click', () => speak(input.value, source));
    byId('speak-result').addEventListener('click', () => speak(translation, target));
    byId('copy-result').addEventListener('click', () => copy(translation));
    byId('share-result').addEventListener('click', async () => {
        if (!navigator.share) return copy(translation);
        try { await navigator.share({text: translation}); } catch (error) {
            if (error.name !== 'AbortError') await copy(translation);
        }
    });
    microphone.addEventListener('click', () => startRecognition());
    byId('source-turn').addEventListener('click', () => { cancelRecognition(); byId('conversation-dialog').close(); startRecognition(true); });
    byId('target-turn').addEventListener('click', () => { cancelRecognition(); byId('conversation-dialog').close(); startRecognition(true, true); });
    byId('camera').addEventListener('click', () => byId('image-file').click());
    byId('image-file').addEventListener('change', readImage);
    byId('document-button').addEventListener('click', () => byId('text-file').click());
    byId('text-file').addEventListener('change', async event => {
        const file = event.target.files[0];
        event.target.value = '';
        if (!file) return;
        if (!/\.(txt|csv|md|srt)$/i.test(file.name) || file.size > 1024 * 1024) {
            feedback(uiText("Choose a TXT, CSV, MD, or SRT file under 1 MB.", "Hãy chọn tệp TXT, CSV, MD hoặc SRT dưới 1 MB."), true);
            return;
        }
        cancelRecognition();
        const revision = sourceRevision;
        try {
            const text = new TextDecoder('utf-8', {fatal: true}).decode(await file.arrayBuffer());
            if (revision !== sourceRevision) return;
            if (text.trim()) fillImportedText(text);
            else feedback(uiText("The file contains no text.", "Tệp không có nội dung văn bản."), true);
        } catch {
            feedback(uiText("Could not read the file. Save it as UTF-8.", "Không thể đọc tệp. Hãy lưu tệp ở định dạng UTF-8."), true);
        }
    });
    for (const trigger of document.querySelectorAll('[data-open]')) {
        trigger.addEventListener('click', () => byId(trigger.dataset.open).showModal());
    }
    speechRate.addEventListener('change', () => { preferences.rate = speechRate.value; persist(); });
    saveHistory.addEventListener('change', () => {
        preferences.save = saveHistory.checked;
        if (!preferences.save) preferences.history = [];
        persist();
        renderHistory();
    });
    window.addEventListener('pagehide', () => { cancelRecognition(); stopSpeaking(); });
    renderHistory();
    refresh();
})();
