(() => {
    const byId = id => document.getElementById(id);
    const form = byId('grammar-form');
    const input = byId('inputText');
    const check = byId('check-btn');
    const count = byId('grammar-count');
    const status = byId('grammar-status');
    const empty = byId('grammar-empty');
    const report = byId('grammar-report');
    const copyButton = byId('grammar-copy');
    const shareButton = byId('grammar-share');
    const file = byId('grammar-file');
    const voice = byId('grammar-voice');
    const Recognition = window.SpeechRecognition || window.webkitSpeechRecognition;
    let request;
    let recognition;
    let revision = 0;
    let summary = '';

    function message(text = '', error = false) {
        status.textContent = text;
        status.classList.toggle('is-error', error);
    }

    function refresh() {
        count.textContent = input.value.length + ' / ' + input.maxLength;
        check.disabled = !input.value.trim() || Boolean(request) || Boolean(recognition);
        check.querySelector('span').textContent = request ? 'Checking…' : 'Check Grammar';
        copyButton.disabled = shareButton.disabled = !summary;
        voice.setAttribute('aria-pressed', String(Boolean(recognition)));
        voice.querySelector('span').textContent = recognition ? 'Stop Recording' : 'Voice Input';
    }

    function invalidate() {
        revision++;
        request?.abort();
        request = null;
        summary = '';
        empty.hidden = false;
        report.hidden = true;
        report.replaceChildren();
        message();
        refresh();
    }

    function setInput(text) {
        input.value = text.slice(0, input.maxLength).replace(/[\uD800-\uDBFF]$/, '');
        invalidate();
    }

    function add(parent, tag, className, text) {
        const node = document.createElement(tag);
        if (className) node.className = className;
        if (text != null) node.textContent = text;
        parent.append(node);
        return node;
    }

    function icon(parent, className) {
        add(parent, 'i', 'fa-solid ' + className).setAttribute('aria-hidden', 'true');
    }

    function section(name, symbol, className = '') {
        const card = add(report, 'section', 'grammar-report-card ' + className);
        const heading = add(card, 'h3', 'grammar-report-heading');
        icon(heading, symbol);
        heading.append(name);
        return card;
    }

    function issueFrom(match, text) {
        const type = match.rule?.issueType;
        const category = match.rule?.category?.id;
        let label = 'Grammar';
        if (type === 'misspelling') label = 'Spelling';
        else if (type === 'style' || type === 'register') label = 'Style';
        else if (category === 'PUNCTUATION') label = 'Punctuation';
        else if (category === 'CASING') label = 'Capitalization';
        else if (type === 'typographical' || type === 'whitespace') label = 'Typography';

        const offset = match.offset;
        const length = match.length;
        const valid = Number.isInteger(offset) && Number.isInteger(length)
            && offset >= 0 && length >= 0 && offset + length <= text.length;
        const start = valid ? Math.max(0, offset - 18) : 0;
        const end = valid ? Math.min(text.length, offset + length + 22) : 0;
        return {
            label,
            ruleId: match.rule?.id,
            message: match.message || 'Review this part of your text.',
            before: valid ? (start ? '…' : '') + text.slice(start, offset) : '',
            original: valid ? text.slice(offset, offset + length) : '',
            after: valid ? text.slice(offset + length, end) + (end < text.length ? '…' : '') : '',
            replacements: (match.replacements ?? []).map(item => item.value)
                .filter(value => typeof value === 'string').slice(0, 3)
        };
    }

    function addCorrection(list, issue, expanded) {
        const row = add(list, 'li', 'grammar-correction');
        add(row, 'span', 'grammar-issue-badge' + (issue.label === 'Style' ? ' is-style' : ''), issue.label);
        const content = add(row, 'div', 'grammar-issue-content');
        if (issue.replacements.length) {
            const comparison = add(content, 'div', 'grammar-comparison');
            const original = add(comparison, 'span');
            original.append(issue.before);
            add(original, 'mark', 'grammar-original', issue.original || '∅');
            original.append(issue.after);
            icon(comparison, 'fa-arrow-right');
            const corrected = add(comparison, 'span');
            corrected.append(issue.before);
            if (issue.replacements[0] === '') {
                add(corrected, 'span', 'grammar-corrected', '(remove)');
            } else {
                add(corrected, 'mark', 'grammar-corrected', issue.replacements[0]);
            }
            corrected.append(issue.after);
        }
        if (expanded || !issue.replacements.length) add(content, 'p', 'grammar-issue-message', issue.message);
        if (expanded && issue.replacements.length > 1) {
            add(content, 'p', 'grammar-issue-message',
                'Other options: ' + issue.replacements.slice(1).map(value => value || '(remove)').join(', '));
        }
    }

    function addChips(parent, words, label) {
        const list = add(parent, 'ul', 'grammar-word-chips');
        list.setAttribute('aria-label', label);
        for (const word of words) add(list, 'li', '', word);
    }

    function prepareGrammarText(text) {
        const capitalization = [];
        // Normalize likely first-person pronouns so agreement rules can parse the sentence.
        // Replacing one character keeps the API's offsets aligned with the original input.
        const analysisText = text.replace(/(?<![\p{L}\p{M}\p{N}_])i(?=[ \t]+\p{L}|['’](?:m|ve|d|ll)\b)/gu,
            (_, offset) => {
                capitalization.push({
                    offset,
                    length: 1,
                    message: 'The personal pronoun “I” should be uppercase.',
                    replacements: [{value: 'I'}],
                    rule: {id: 'I_LOWERCASE', issueType: 'typographical', category: {id: 'CASING'}}
                });
                return 'I';
            });
        return {analysisText, capitalization};
    }

    function showMatches(matches, text) {
        report.replaceChildren();
        const issues = matches.map(match => issueFrom(match, text));
        const words = text.match(/[a-z]+(?:['’][a-z]+)*/gi) ?? [];
        const penalty = issues.reduce((total, issue) => total + (issue.label === 'Style' ? .5 : 1), 0);
        const score = Math.max(0, Math.round(100 - penalty * 100 / Math.max(words.length, 12)));
        const countText = issues.length ? issues.length + (issues.length === 1 ? ' suggestion' : ' suggestions') : 'No issues found in this text.';
        const headline = score >= 90 ? 'Great!' : score >= 75 ? 'Good work!' : 'Keep improving!';
        const scoreCard = add(report, 'section', 'grammar-score-card');
        const ring = add(scoreCard, 'div', 'grammar-score-ring');
        ring.style.setProperty('--score-progress', score + '%');
        const figures = add(ring, 'div', 'grammar-score-number');
        add(figures, 'strong', '', score);
        add(figures, 'span', '', '/100');
        ring.setAttribute('aria-label', 'Estimated score: ' + score + ' out of 100');
        const scoreCopy = add(scoreCard, 'div', 'grammar-score-copy');
        add(scoreCopy, 'small', '', 'Estimated writing score');
        add(scoreCopy, 'h3', '', headline);
        add(scoreCopy, 'p', '', countText);

        const corrections = section('Corrections & Suggestions', 'fa-wand-magic-sparkles', 'grammar-corrections');
        if (issues.length) {
            const preview = add(corrections, 'ol', 'grammar-correction-list grammar-correction-preview');
            const featured = [...issues.filter(issue => issue.label === 'Grammar'),
                ...issues.filter(issue => issue.label !== 'Grammar')];
            for (const issue of featured.slice(0, 2)) addCorrection(preview, issue, false);
            const details = add(corrections, 'details', 'grammar-report-details');
            add(details, 'summary', '', 'See details');
            const expanded = add(details, 'ol', 'grammar-correction-list');
            for (const issue of issues) addCorrection(expanded, issue, true);
            details.addEventListener('toggle', () => {
                preview.hidden = details.open;
                details.querySelector('summary').textContent = details.open ? 'Hide details' : 'See details';
            });
        } else {
            add(corrections, 'p', 'grammar-issue-message', 'No corrections suggested.');
        }

        const vocabulary = section('Vocabulary & Grammar', 'fa-book-open', 'grammar-vocabulary');
        const keywords = [...new Set(words.filter(word => word.length > 3).map(word => word.toLowerCase()))];
        const labels = [...new Set(issues.map(issue => issue.label))];
        if (labels.length) addChips(vocabulary, labels, 'Areas checked in the suggestions');
        if (keywords.length) {
            addChips(vocabulary, keywords.slice(0, 6), 'Words from your text');
            if (keywords.length > 6) {
                const more = add(vocabulary, 'details', 'grammar-report-details');
                add(more, 'summary', '', 'Show more');
                addChips(more, keywords.slice(6), 'More words from your text');
            }
        } else if (!labels.length) {
            add(vocabulary, 'p', 'grammar-issue-message', 'No vocabulary highlights for this text.');
        }
        const tips = {
            Grammar: 'Read each sentence aloud and check that its subject and verb agree.',
            Spelling: 'Read unfamiliar words slowly, then check their spelling in a dictionary.',
            Style: 'Use short, direct sentences. Keep words that add meaning.',
            Punctuation: 'Read where each sentence pauses and check the punctuation there.',
            Capitalization: 'Capitalize the first word of a sentence and proper names.',
            Typography: 'Check for extra spaces and misplaced punctuation.'
        };
        const tipText = issues.some(issue => issue.ruleId === 'NON3PRS_VERB')
            ? 'Use the base verb form after “I”, “you”, “we”, and “they”: “I help.”'
            : issues[0]?.ruleId === 'EN_A_VS_AN'
                ? 'Choose “a” or “an” based on the sound that starts the next word.'
                : tips[issues[0]?.label] ?? 'Read the text aloud once to catch unclear phrasing or missing words.';
        const tip = section('Writing Tip', 'fa-lightbulb', 'grammar-writing-tip');
        add(tip, 'p', 'grammar-issue-message', tipText);

        summary = [
            'Estimated writing score: ' + score + '/100',
            countText,
            ...issues.map(issue => issue.message + (issue.replacements.length
                ? ' — Try: ' + issue.replacements.map(value => value || '(remove this text)').join(', ') : '')),
            'Writing Tip: ' + tipText
        ].join('\n');
        empty.hidden = true;
        report.hidden = false;
        byId('result-output').scrollTop = 0;
    }

    function cancelVoice() {
        if (!recognition) return;
        const recording = recognition;
        recognition = null;
        recording.abort();
    }

    form.addEventListener('submit', async event => {
        event.preventDefault();
        const text = input.value.trim();
        if (!text || request || recognition) return;
        invalidate();
        const active = new AbortController();
        request = active;
        const timeout = setTimeout(() => active.abort(), 10000);
        message('Checking your text…');
        refresh();
        try {
            const {analysisText, capitalization} = prepareGrammarText(text);
            const response = await fetch('https://api.languagetool.org/v2/check', {
                method: 'POST',
                headers: {'Content-Type': 'application/x-www-form-urlencoded'},
                body: new URLSearchParams({text: analysisText, language: 'en-US'}),
                signal: active.signal
            });
            if (request !== active) return;
            if (response.status === 429) {
                message('The grammar checker is busy. Try again in a minute.', true);
                return;
            }
            if (!response.ok) throw new Error('Grammar service unavailable');
            const data = await response.json();
            if (request !== active) return;
            if (!Array.isArray(data.matches)) throw new Error('Invalid grammar response');
            const matches = [...data.matches, ...capitalization].sort((a, b) => a.offset - b.offset);
            showMatches(matches, text);
            message(matches.length ? 'Grammar check complete.' : 'No issues found.');
        } catch {
            if (request === active) message('Could not check grammar. Please try again.', true);
        } finally {
            clearTimeout(timeout);
            if (request === active) {
                request = null;
                refresh();
            }
        }
    });

    input.addEventListener('input', () => { cancelVoice(); invalidate(); });
    input.addEventListener('keydown', event => {
        if ((event.ctrlKey || event.metaKey) && event.key === 'Enter') {
            event.preventDefault();
            form.requestSubmit();
        }
    });

    async function copy() {
        try {
            await navigator.clipboard.writeText(summary);
            message('Analysis copied.');
        } catch {
            message('Could not copy. You can select the analysis and copy it manually.', true);
        }
    }

    copyButton.addEventListener('click', copy);
    shareButton.addEventListener('click', async () => {
        if (!navigator.share) {
            await copy();
            return;
        }
        try {
            await navigator.share({title: 'Grammar Check', text: summary});
        } catch (error) {
            if (error.name !== 'AbortError') await copy();
        }
    });

    byId('grammar-attach').addEventListener('click', () => file.click());
    file.addEventListener('change', async () => {
        const selected = file.files[0];
        file.value = '';
        if (!selected) return;
        if (!/\.txt$/i.test(selected.name) || selected.size > 1024 * 1024) {
            message('Choose a TXT file smaller than 1 MB.', true);
            return;
        }
        cancelVoice();
        const current = revision;
        try {
            const text = new TextDecoder('utf-8', {fatal: true}).decode(await selected.arrayBuffer());
            if (current !== revision) return;
            setInput(text);
            if (text.length > input.maxLength) message('Only the first ' + input.maxLength + ' characters were loaded.');
            input.focus();
        } catch {
            if (current === revision) message('Could not read the file. Use UTF-8 text.', true);
        }
    });

    voice.addEventListener('click', () => {
        if (recognition) {
            recognition.stop();
            return;
        }
        if (!Recognition) {
            message('This browser does not support voice input. Type or paste your text instead.', true);
            return;
        }
        invalidate();
        const recording = new Recognition();
        recognition = recording;
        recording.lang = 'en-US';
        const original = input.value;
        recording.onresult = event => {
            if (recognition !== recording) return;
            const transcript = Array.from(event.results, result => result[0].transcript).join(' ').trim();
            setInput([original.trimEnd(), transcript].filter(Boolean).join(' '));
        };
        recording.onerror = event => {
            if (recognition !== recording) return;
            message(event.error === 'not-allowed' ? 'Allow microphone access and try again.'
                : 'Voice input ended before text was recognized.', true);
        };
        recording.onend = () => {
            if (recognition !== recording) return;
            recognition = null;
            if (status.textContent === 'Listening…') message();
            refresh();
        };
        try {
            recording.start();
            message('Listening…');
        } catch {
            recognition = null;
            message('Could not open the microphone.', true);
        }
        refresh();
    });

    window.addEventListener('pagehide', () => { cancelVoice(); request?.abort(); });
    refresh();
})();
