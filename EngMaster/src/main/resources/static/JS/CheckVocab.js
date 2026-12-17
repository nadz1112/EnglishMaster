(() => {
    const dialog = document.querySelector('#vocab-dialog');
    const form = dialog.querySelector('#vocab-form');
    const input = dialog.querySelector('#wordInput');
    const status = dialog.querySelector('#vocab-status');
    const result = dialog.querySelector('#result');
    const englishUi = document.documentElement.lang === 'en';
    const partsOfSpeech = englishUi
        ? {n: 'Noun', v: 'Verb', adj: 'Adjective', adv: 'Adverb'}
        : {n: 'Danh từ', v: 'Động từ', adj: 'Tính từ', adv: 'Trạng từ'};
    const labels = englishUi ? {
        expired: "Your session has expired. Please sign in again.",
        busy: "The dictionary is receiving too many requests. Try again later.",
        invalid: "The word or phrase is invalid.",
        unavailable: "The dictionary is unavailable. Try again later.",
        speechUnsupported: "This browser cannot play the pronunciation.",
        playbackError: "The browser could not play the audio.",
        listen: "Listen to pronunciation",
        noPronunciation: "No pronunciation is available for this word.",
        vietnamese: "Vietnamese meanings",
        noVietnamese: "No Vietnamese meanings are available for this word.",
        credit: "thichhoc.com English–Vietnamese dictionary",
        sources: " · Extracted and repackaged from sources including WordNet 3.1, CMUdict, and Wiktionary.",
        english: "English definitions",
        noEnglish: "No English definitions are available.",
        empty: "Enter an English word or phrase.",
        loading: "Looking up the word…",
        notFound: "Word not found. Check the spelling.",
        headword: "Base form: "
    } : {
        expired: "Phiên đăng nhập đã hết. Hãy đăng nhập lại.",
        busy: "Từ điển đang nhận nhiều yêu cầu. Hãy thử lại sau.",
        invalid: "Từ hoặc cụm từ tìm kiếm không hợp lệ.",
        unavailable: "Không thể kết nối với từ điển lúc này. Hãy thử lại sau.",
        speechUnsupported: "Không thể phát âm từ này trên trình duyệt hiện tại.",
        playbackError: "Trình duyệt không phát được âm thanh.",
        listen: "Nghe phát âm",
        noPronunciation: "Chưa có phát âm cho từ này.",
        vietnamese: "Nghĩa tiếng Việt",
        noVietnamese: "Chưa có nghĩa tiếng Việt cho từ này.",
        credit: "Từ điển Anh–Việt thichhoc.com",
        sources: " · Trích lọc và đóng gói lại. Nguồn gốc gồm WordNet 3.1, CMUdict và Wiktionary.",
        english: "Định nghĩa tiếng Anh",
        noEnglish: "Chưa có định nghĩa tiếng Anh.",
        empty: "Hãy nhập một từ hoặc cụm từ tiếng Anh.",
        loading: "Đang tra từ…",
        notFound: "Không tìm thấy từ này. Hãy kiểm tra lại cách viết.",
        headword: "Dạng gốc: "
    };
    let currentLookup;
    let playingAudio;
    let utterance;

    function add(parent, tag, text, cssClass) {
        const element = document.createElement(tag);
        if (text) element.textContent = text;
        if (cssClass) element.className = cssClass;
        parent.append(element);
        return element;
    }

    async function fetchEntry(url, signal) {
        const response = await fetch(url, {signal});
        if (response.status === 404) return null;
        if (!response.ok) {
            const error = new Error('Lookup failed.');
            error.status = response.status;
            throw error;
        }
        return response.json();
    }

    function errorMessage(error) {
        if (error?.status === 401) return labels.expired;
        if (error?.status === 429) return labels.busy;
        if (error?.status === 400) return labels.invalid;
        return labels.unavailable;
    }

    function stopPronunciation() {
        if (playingAudio) {
            const audio = playingAudio;
            playingAudio = null;
            audio.pause();
        }
        if (utterance) {
            utterance = null;
            window.speechSynthesis.cancel();
        }
    }

    function audioUrl(value) {
        if (!value) return null;
        try {
            const url = new URL(value.startsWith('//') ? 'https:' + value : value);
            return url.protocol === 'https:' ? url.href : null;
        } catch {
            return null;
        }
    }

    function canSpeak() {
        return 'speechSynthesis' in window && 'SpeechSynthesisUtterance' in window;
    }

    function speak(word, playbackStatus) {
        if (!canSpeak()) {
            playbackStatus.textContent = labels.speechUnsupported;
            return;
        }
        utterance = new SpeechSynthesisUtterance(word);
        utterance.lang = 'en-US';
        const spoken = utterance;
        spoken.onerror = () => {
            if (utterance === spoken) {
                utterance = null;
                playbackStatus.textContent = labels.playbackError;
            }
        };
        spoken.onend = () => {
            if (utterance === spoken) utterance = null;
        };
        window.speechSynthesis.speak(spoken);
    }

    function addPronunciation(word, vietnamese, english) {
        const pronunciations = new Set();
        let audio;
        for (const entry of english ?? []) {
            if (entry.phonetic) pronunciations.add(entry.phonetic);
            for (const phonetic of entry.phonetics ?? []) {
                if (phonetic.text) pronunciations.add(phonetic.text);
                audio ??= audioUrl(phonetic.audio);
            }
        }
        if (!pronunciations.size) {
            for (const phonetic of vietnamese?.phonetics ?? []) pronunciations.add(phonetic);
        }
        const row = add(result, 'div', '', 'vocab-pronunciation');
        if (pronunciations.size) {
            add(row, 'span', [...pronunciations].join(' · '), 'vocab-ipa');
        }
        if (audio || canSpeak()) {
            const button = add(row, 'button', labels.listen, 'vocab-audio');
            button.type = 'button';
            const playbackStatus = add(row, 'span', '', 'vocab-playback-status');
            playbackStatus.setAttribute('role', 'status');
            button.addEventListener('click', async () => {
                stopPronunciation();
                playbackStatus.textContent = '';
                if (!audio) {
                    speak(word, playbackStatus);
                    return;
                }
                const recording = new Audio(audio);
                playingAudio = recording;
                try {
                    await recording.play();
                } catch {
                    if (playingAudio === recording) {
                        playingAudio = null;
                        speak(word, playbackStatus);
                    }
                }
            });
        } else if (!pronunciations.size) {
            add(row, 'span', labels.noPronunciation, 'vocab-muted');
        }
    }

    function addVietnameseMeanings(entry, error) {
        const section = add(result, 'section', '', 'vocab-section');
        add(section, 'h4', labels.vietnamese);
        if (!entry) {
            add(section, 'p', error ? errorMessage(error) : labels.noVietnamese, 'vocab-muted');
            return;
        }
        const groups = new Map();
        for (const {partOfSpeech, text} of entry.meanings) {
            if (!groups.has(partOfSpeech)) groups.set(partOfSpeech, []);
            groups.get(partOfSpeech).push(text);
        }
        for (const [partOfSpeech, meanings] of groups) {
            add(section, 'p', partsOfSpeech[partOfSpeech] ?? partOfSpeech, 'vocab-part');
            const list = add(section, 'ul');
            for (const meaning of meanings) add(list, 'li', meaning);
        }
        const credit = add(section, 'p', '', 'vocab-credit');
        const link = add(credit, 'a', labels.credit);
        link.href = 'https://github.com/thichhoc-org/thichhoc-dict/tree/v0.9.0';
        credit.append(' · ');
        const license = add(credit, 'a', 'CC BY-SA 4.0');
        license.href = 'https://creativecommons.org/licenses/by-sa/4.0/';
        credit.append(labels.sources);
    }

    function addEnglishMeanings(entries, error) {
        const groups = new Map();
        for (const entry of entries ?? []) {
            for (const meaning of entry.meanings ?? []) {
                const part = meaning.partOfSpeech || 'Other';
                if (!groups.has(part)) groups.set(part, new Map());
                const definitions = groups.get(part);
                for (const {definition, example} of meaning.definitions ?? []) {
                    if (definition && (!definitions.has(definition) || example)) {
                        definitions.set(definition, example);
                    }
                }
            }
        }
        const section = add(result, 'details', '', 'vocab-section vocab-english');
        add(section, 'summary', labels.english);
        if (!groups.size) {
            add(section, 'p', error ? errorMessage(error) : labels.noEnglish, 'vocab-muted');
            return;
        }
        for (const [part, definitions] of groups) {
            add(section, 'p', part, 'vocab-part');
            const list = add(section, 'ol');
            for (const [definition, example] of definitions) {
                const item = add(list, 'li', definition);
                if (example) add(item, 'span', example, 'vocab-example');
            }
        }
    }

    form.addEventListener('submit', async event => {
        event.preventDefault();
        currentLookup?.abort();
        currentLookup = null;
        stopPronunciation();
        result.replaceChildren();
        const word = input.value.trim().toLowerCase();
        if (!word) {
            status.textContent = labels.empty;
            input.focus();
            return;
        }

        const request = new AbortController();
        currentLookup = request;
        status.textContent = labels.loading;
        const timeout = setTimeout(() => request.abort(), 8000);
        const translation = new URL(form.dataset.translationUrl, document.baseURI);
        translation.searchParams.set('word', word);
        const english = 'https://api.dictionaryapi.dev/api/v2/entries/en/' + encodeURIComponent(word);
        const [vi, en] = await Promise.allSettled([
            fetchEntry(translation, request.signal),
            fetchEntry(english, request.signal)
        ]);
        clearTimeout(timeout);
        if (currentLookup !== request) return;

        const viEntry = vi.value;
        const enEntries = Array.isArray(en.value) ? en.value : null;
        if (!viEntry && !enEntries?.length) {
            status.textContent = vi.status === 'rejected' || en.status === 'rejected'
                ? errorMessage(vi.reason?.status ? vi.reason : en.reason ?? vi.reason)
                : labels.notFound;
            return;
        }

        status.textContent = '';
        add(result, 'h3', enEntries?.[0]?.word || word);
        if (viEntry && viEntry.headword.toLowerCase() !== word) {
            add(result, 'p', labels.headword + viEntry.headword, 'vocab-muted');
        }
        addPronunciation(word, viEntry, enEntries);
        addVietnameseMeanings(viEntry, vi.reason);
        addEnglishMeanings(enEntries, en.reason);
    });

    for (const trigger of document.querySelectorAll('[data-open-vocab]')) {
        trigger.addEventListener('click', () => dialog.showModal());
    }
    dialog.addEventListener('click', event => {
        if (event.target !== dialog) return;
        const bounds = dialog.getBoundingClientRect();
        if (event.clientX < bounds.left || event.clientX > bounds.right
                || event.clientY < bounds.top || event.clientY > bounds.bottom) {
            dialog.close();
        }
    });
    dialog.addEventListener('close', () => {
        currentLookup?.abort();
        currentLookup = null;
        status.textContent = '';
        stopPronunciation();
    });
    if (new URLSearchParams(window.location.search).get('lookup') === 'vocab') {
        dialog.showModal();
    }
})();
