(() => {
    const byId = id => document.getElementById(id);
    const app = byId('tutor');
    const history = byId('chat-history');
    const messages = byId('chat-messages');
    const scroller = byId('chat-scroll');
    const form = byId('chat-form');
    const input = byId('chat-input');
    const send = byId('chat-send');
    const file = byId('chat-file');
    const mic = byId('chat-mic');
    const saved = byId('chat-saved');
    const search = byId('chat-search');
    const sessionPill = byId('chat-session-pill');
    const activity = byId('chat-activity');
    const toggle = byId('chat-history-toggle');
    const overlay = byId('chat-overlay');
    const chatUrl = app.dataset.chatUrl;
    const activeStorageKey = 'masterenglish.ai-tutor.active.' + app.dataset.account;
    const pending = new Set();
    const failed = new Map();
    const conversationCache = new Map();

    let library = [];
    let bookmarks = [];
    let active = newChat();
    let attachment = null;
    let showSaved = false;
    let searchQuery = '';
    let searchTimer = null;
    let recognition = null;

    const symbols = {
        bot: 'robot', user: 'user', check: 'check', comment: 'comment',
        like: 'thumbs-up', dislike: 'thumbs-down', copy: 'copy', bookmark: 'bookmark',
        share: 'share-nodes', pen: 'pen', trash: 'trash'
    };

    function element(tag, className, text) {
        const node = document.createElement(tag);
        if (className) node.className = className;
        if (text != null) node.textContent = text;
        return node;
    }

    function icon(name) {
        const node = element('i', 'fa-solid fa-' + symbols[name]);
        node.setAttribute('aria-hidden', 'true');
        return node;
    }

    function newChat() {
        return { id: null, title: '', updatedAt: null, hasSummary: false, messages: [] };
    }

    function sessionKey(chat) {
        return chat?.id != null ? String(chat.id) : '__new__';
    }

    function saveActiveId(id) {
        try {
            if (id != null) localStorage.setItem(activeStorageKey, String(id));
            else localStorage.removeItem(activeStorageKey);
        } catch {
            // Ignore storage quota/privacy mode errors
        }
    }

    function readActiveId() {
        try {
            const raw = localStorage.getItem(activeStorageKey);
            const parsed = raw ? Number(raw) : NaN;
            return Number.isInteger(parsed) && parsed > 0 ? parsed : null;
        } catch {
            return null;
        }
    }

    function createClientId() {
        return crypto.randomUUID?.() ?? Array.from(crypto.getRandomValues(new Uint32Array(4))).join('-');
    }

    function formattedTime(time) {
        return new Intl.DateTimeFormat('en', { hour: '2-digit', minute: '2-digit', hour12: false }).format(time);
    }

    function dateGroup(time) {
        const now = new Date();
        const then = new Date(time);
        if (now.toDateString() === then.toDateString()) return 'Today';
        now.setDate(now.getDate() - 1);
        return now.toDateString() === then.toDateString() ? 'Yesterday' : 'Earlier';
    }

    function setStatus(text) {
        const status = byId('chat-status');
        status.textContent = text;
        status.hidden = !text;
    }

    function updateSessionPill() {
        if (!sessionPill) return;
        if (active.id == null) {
            sessionPill.textContent = 'New session';
            return;
        }
        const count = active.messages.length;
        sessionPill.textContent = active.hasSummary
            ? `Session #${active.id} · ${count} msgs · Memory summarized`
            : `Session #${active.id} · ${count} msgs`;
    }

    async function fetchJson(url, options = {}) {
        const response = await fetch(url, {
            headers: { 'Content-Type': 'application/json', ...(options.headers || {}) },
            ...options
        });
        if (response.status === 401) {
            window.location.href = '/User/LogIn';
            throw new Error('Unauthorized');
        }
        if (!response.ok) {
            throw new Error(`HTTP ${response.status}`);
        }
        if (response.status === 204) return null;
        return response.json();
    }

    async function loadConversations(query = searchQuery) {
        const suffix = query ? `?q=${encodeURIComponent(query)}` : '';
        const list = await fetchJson(`${chatUrl}/conversations${suffix}`);
        library = Array.isArray(list) ? list : [];
        renderHistory();
    }

    async function loadBookmarks() {
        const list = await fetchJson(`${chatUrl}/bookmarks`);
        bookmarks = Array.isArray(list) ? list : [];
        renderHistory();
    }

    async function openConversationById(id, messageId) {
        recognition?.stop();
        if (conversationCache.has(id)) {
            active = conversationCache.get(id);
            render();
        }
        try {
            const loaded = await fetchJson(`${chatUrl}/conversations/${id}`);
            const normalized = {
                id: loaded.id,
                title: loaded.title || 'Conversation',
                updatedAt: loaded.updatedAt ? new Date(loaded.updatedAt).getTime() : Date.now(),
                hasSummary: Boolean(loaded.summary),
                messages: Array.isArray(loaded.messages) ? loaded.messages : []
            };
            conversationCache.set(id, normalized);
            active = normalized;
            saveActiveId(id);
            input.value = '';
            clearAttachment();
            showSidebar(false);
            render();
            if (messageId) {
                messages.querySelectorAll('[data-message-id]').forEach(node => {
                    if (node.dataset.messageId === messageId) node.scrollIntoView({ block: 'center' });
                });
            } else {
                input.focus();
            }
        } catch {
            setStatus('Could not load this conversation.');
        }
    }

    function openNewChat() {
        recognition?.stop();
        active = newChat();
        saveActiveId(null);
        input.value = '';
        clearAttachment();
        showSidebar(false);
        render();
        input.focus();
    }

    async function renameConversation(summary) {
        const proposed = window.prompt('Rename conversation:', summary.title || '');
        if (proposed === null) return;
        const trimmed = proposed.replace(/\s+/g, ' ').trim();
        if (!trimmed) return;
        try {
            const updated = await fetchJson(`${chatUrl}/conversations/${summary.id}`, {
                method: 'PATCH',
                body: JSON.stringify({ title: trimmed })
            });
            if (conversationCache.has(summary.id)) {
                conversationCache.get(summary.id).title = updated.title;
            }
            if (active.id === summary.id) active.title = updated.title;
            await loadConversations();
            setStatus('Conversation renamed.');
        } catch {
            setStatus('Could not rename this conversation.');
        }
    }

    async function deleteConversation(summary) {
        if (!window.confirm(`Delete conversation "${summary.title}"?`)) return;
        try {
            await fetchJson(`${chatUrl}/conversations/${summary.id}`, { method: 'DELETE' });
            conversationCache.delete(summary.id);
            if (active.id === summary.id) {
                active = newChat();
                saveActiveId(null);
            }
            await loadConversations();
            if (showSaved) await loadBookmarks();
            render();
            setStatus('Conversation deleted.');
        } catch {
            setStatus('Could not delete this conversation.');
        }
    }

    function renderHistory() {
        history.replaceChildren();
        if (showSaved) {
            if (!bookmarks.length) history.append(element('p', '', 'No bookmarked replies yet.'));
            for (const item of bookmarks) {
                const button = element('button');
                button.type = 'button';
                const label = item.text.replace(/\s+/g, ' ').slice(0, 72);
                button.append(icon('bookmark'), element('span', '', label));
                button.title = `${item.conversationTitle}: ${label}`;
                button.addEventListener('click', () => openConversationById(item.conversationId, item.messageId));
                history.append(button);
            }
            return;
        }
        const latest = [...library].sort((a, b) => (b.updatedAt || 0) - (a.updatedAt || 0));
        if (!latest.length) {
            history.append(element('p', '', searchQuery ? 'No matching conversations.' : 'New conversations will appear here.'));
            return;
        }
        let previousGroup;
        for (const item of latest) {
            const group = dateGroup(item.updatedAt || Date.now());
            if (group !== previousGroup) {
                history.append(element('p', 'history-date', group));
                previousGroup = group;
            }
            const row = element('div', 'tutor-history-item' + (item.id === active.id ? ' is-active' : ''));
            const openBtn = element('button', 'tutor-history-open');
            openBtn.type = 'button';
            openBtn.append(icon('comment'), element('span', '', item.title || 'Conversation'));
            openBtn.title = item.title || 'Conversation';
            if (item.id === active.id) openBtn.setAttribute('aria-current', 'true');
            openBtn.addEventListener('click', () => openConversationById(item.id));

            const renameBtn = element('button', 'tutor-icon tutor-history-act');
            renameBtn.type = 'button';
            renameBtn.title = 'Rename';
            renameBtn.setAttribute('aria-label', 'Rename conversation');
            renameBtn.append(icon('pen'));
            renameBtn.addEventListener('click', event => {
                event.stopPropagation();
                renameConversation(item);
            });

            const deleteBtn = element('button', 'tutor-icon tutor-history-act tutor-history-del');
            deleteBtn.type = 'button';
            deleteBtn.title = 'Delete';
            deleteBtn.setAttribute('aria-label', 'Delete conversation');
            deleteBtn.append(icon('trash'));
            deleteBtn.addEventListener('click', event => {
                event.stopPropagation();
                deleteConversation(item);
            });

            row.append(openBtn, renameBtn, deleteBtn);
            history.append(row);
        }
    }

    function showSidebar(open) {
        app.classList.toggle('is-history-open', open);
        toggle.setAttribute('aria-expanded', String(open));
        overlay.hidden = !open;
        if (open) byId('chat-new').focus();
    }

    function render() {
        setStatus(failed.get(sessionKey(active)) || '');
        updateSessionPill();
        renderHistory();
        renderConversation();
        updateComposer();
    }

    function renderConversation() {
        messages.replaceChildren();
        messages.append(renderMessage({
            role: 'assistant',
            text: 'Hello! I’m your AI Tutor. How can I help you with your English today?'
        }));
        for (const turn of active.messages) messages.append(renderMessage(turn));
        if (pending.has(sessionKey(active))) {
            messages.append(renderMessage({ role: 'assistant', text: 'AI Tutor is replying…', pending: true }));
        }
        byId('chat-starters').hidden = active.messages.length > 0;
        scroller.scrollTop = scroller.scrollHeight;
    }

    function renderMessage(turn) {
        const fromUser = turn.role === 'user';
        const row = element('div', 'tutor-message' + (fromUser ? ' is-user' : ''));
        if (turn.id) row.dataset.messageId = turn.id;
        const avatar = element('span', 'tutor-avatar');
        avatar.setAttribute('aria-hidden', 'true');
        avatar.append(icon(fromUser ? 'user' : 'bot'));
        const body = element('div', 'tutor-message-body');
        const bubble = element('div', 'tutor-bubble' + (turn.pending ? ' tutor-thinking' : ''));
        bubble.setAttribute('aria-label', fromUser ? 'Your message' : 'AI Tutor');
        if (fromUser) {
            bubble.textContent = turn.text;
            if (turn.attachmentName || turn.attachment?.name) {
                bubble.append(element('p', 'tutor-message-meta', 'Attached: ' + (turn.attachmentName || turn.attachment.name)));
            }
        } else {
            renderMarkdown(bubble, turn.text);
        }
        body.append(bubble);
        if (turn.time) {
            const stamp = element('time', 'tutor-message-meta', formattedTime(turn.time));
            stamp.dateTime = new Date(turn.time).toISOString();
            if (fromUser) stamp.append(icon('check'));
            body.append(stamp);
        }
        if (!fromUser && turn.id && active.id != null) body.append(messageActions(turn));
        row.append(avatar, body);
        return row;
    }

    function messageActions(turn) {
        const actions = element('div', 'tutor-message-actions');
        const conversationId = active.id;
        for (const [name, label] of [['like', 'Helpful'], ['dislike', 'Not helpful'], ['copy', 'Copy reply'],
            ['bookmark', 'Bookmark reply'], ['share', 'Share reply']]) {
            const button = element('button', 'tutor-icon');
            button.type = 'button';
            button.title = label;
            button.setAttribute('aria-label', label);
            button.append(icon(name));
            if (name !== 'copy' && name !== 'share') {
                const pressed = () => button.setAttribute('aria-pressed', String(name === 'bookmark' ? !!turn.saved : turn.vote === name));
                pressed();
                button.addEventListener('click', async () => {
                    const prevSaved = turn.saved;
                    const prevVote = turn.vote;
                    const payload = {};
                    if (name === 'bookmark') {
                        turn.saved = !turn.saved;
                        payload.saved = turn.saved;
                    } else {
                        turn.vote = turn.vote === name ? null : name;
                        payload.vote = turn.vote || '';
                        actions.querySelectorAll('[data-vote]').forEach(other =>
                            other.setAttribute('aria-pressed', String(other.dataset.vote === turn.vote)));
                    }
                    pressed();
                    try {
                        await fetchJson(`${chatUrl}/conversations/${conversationId}/messages/${encodeURIComponent(turn.id)}`, {
                            method: 'PATCH',
                            body: JSON.stringify(payload)
                        });
                        if (name === 'bookmark') {
                            setStatus(turn.saved ? 'Reply bookmarked.' : 'Bookmark removed.');
                            if (showSaved) await loadBookmarks();
                        }
                    } catch {
                        turn.saved = prevSaved;
                        turn.vote = prevVote;
                        pressed();
                        setStatus('Could not save your feedback.');
                    }
                });
                if (name !== 'bookmark') button.dataset.vote = name;
            } else {
                button.addEventListener('click', async () => {
                    try {
                        if (name === 'share' && navigator.share) {
                            await navigator.share({ title: 'MasterEnglish AI Tutor', text: turn.text });
                            return;
                        }
                        await navigator.clipboard.writeText(turn.text);
                        setStatus('Reply copied.');
                    } catch (error) {
                        if (error.name !== 'AbortError') setStatus('Could not copy or share this reply.');
                    }
                });
            }
            actions.append(button);
        }
        return actions;
    }

    function inlineMarkdown(node, text) {
        const pattern = /(\*\*([^*]+)\*\*|__([^_]+)__|\*([^*]+)\*|\x60([^\x60]+)\x60)/g;
        let offset = 0;
        for (const match of text.matchAll(pattern)) {
            node.append(text.slice(offset, match.index));
            node.append(element(match[5] ? 'code' : match[4] ? 'em' : 'strong', '',
                match[2] || match[3] || match[4] || match[5]));
            offset = match.index + match[0].length;
        }
        node.append(text.slice(offset));
    }

    function tableCells(line) {
        return line.trim().replace(/^\||\|$/g, '').split('|').map(cell => cell.trim());
    }

    function startsTable(lines, at) {
        return lines[at]?.includes('|') && lines[at + 1]?.includes('|')
            && tableCells(lines[at + 1]).every(cell => /^:?-{3,}:?$/.test(cell));
    }

    function renderMarkdown(node, text) {
        const lines = text.replace(/\r\n?/g, '\n').split('\n');
        const isList = line => /^([-*]|\d+\.)\s+/.test(line);
        const isHeading = line => /^#{1,6}\s+/.test(line);
        const isFence = line => /^\x60{3}/.test(line);
        let index = 0;
        while (index < lines.length) {
            const line = lines[index].trim();
            if (!line) {
                index++;
                continue;
            }
            if (startsTable(lines, index)) {
                const wrap = element('div', 'tutor-table');
                const table = element('table');
                const header = table.createTHead().insertRow();
                const columns = tableCells(line);
                columns.forEach(label => {
                    const cell = element('th');
                    cell.scope = 'col';
                    inlineMarkdown(cell, label);
                    header.append(cell);
                });
                index += 2;
                const body = table.createTBody();
                while (index < lines.length && lines[index].includes('|')) {
                    const row = body.insertRow();
                    const cells = tableCells(lines[index++]);
                    columns.forEach((_, col) => inlineMarkdown(row.insertCell(), cells[col] || ''));
                }
                wrap.append(table);
                node.append(wrap);
            } else if (isHeading(line)) {
                const heading = element('h2');
                inlineMarkdown(heading, line.replace(/^#{1,6}\s+/, ''));
                node.append(heading);
                index++;
            } else if (isFence(line)) {
                const code = [];
                for (index++; index < lines.length && !isFence(lines[index].trim()); index++) code.push(lines[index]);
                index++;
                const block = element('pre');
                block.append(element('code', '', code.join('\n')));
                node.append(block);
            } else if (isList(line)) {
                const ordered = /^\d/.test(line);
                const list = element(ordered ? 'ol' : 'ul');
                while (index < lines.length && isList(lines[index].trim()) && /^\d/.test(lines[index].trim()) === ordered) {
                    const item = element('li');
                    inlineMarkdown(item, lines[index++].trim().replace(/^([-*]|\d+\.)\s+/, ''));
                    list.append(item);
                }
                node.append(list);
            } else {
                const paragraph = [line];
                for (index++; index < lines.length; index++) {
                    const next = lines[index].trim();
                    if (!next || startsTable(lines, index) || isHeading(next) || isList(next) || isFence(next)) break;
                    paragraph.push(next);
                }
                const item = element('p');
                inlineMarkdown(item, paragraph.join(' '));
                node.append(item);
            }
        }
    }

    function updateComposer() {
        input.style.height = 'auto';
        input.style.height = Math.min(input.scrollHeight, 124) + 'px';
        send.disabled = (!input.value.trim() && !attachment) || pending.has(sessionKey(active));
    }

    function clearAttachment() {
        attachment = null;
        file.value = '';
        byId('chat-attachment').hidden = true;
        updateComposer();
    }

    async function submit() {
        const text = input.value.trim();
        const chat = active;
        const key = sessionKey(chat);
        if ((!text && !attachment) || pending.has(key)) return;

        const attachedFile = attachment;
        const totalLength = text.length + (attachedFile ? attachedFile.text.length + attachedFile.name.length + 25 : 0);
        if (totalLength > 8000) {
            setStatus('Message and attachment must fit within 8,000 characters.');
            return;
        }

        const optimisticTurn = {
            id: createClientId(),
            role: 'user',
            text,
            attachmentName: attachedFile?.name || null,
            time: Date.now()
        };
        const previousMessages = chat.messages.length;
        chat.messages.push(optimisticTurn);
        input.value = '';
        clearAttachment();
        failed.delete(key);
        pending.add(key);
        render();

        try {
            const response = await fetch(chatUrl, {
                method: 'POST',
                headers: { 'Content-Type': 'application/json' },
                body: JSON.stringify({
                    conversationId: chat.id,
                    message: text,
                    attachmentName: attachedFile?.name ?? null,
                    attachmentText: attachedFile?.text ?? null
                }),
                signal: AbortSignal.timeout(60000)
            });
            if (response.status === 401) {
                window.location.href = '/User/LogIn';
                return;
            }
            if (!response.ok) throw new Error('Chat request failed');
            const data = await response.json();
            if (typeof data.reply !== 'string' || !data.reply.trim()) throw new Error('Empty reply');

            chat.id = data.conversationId ?? chat.id;
            chat.title = data.title || chat.title;
            chat.updatedAt = data.updatedAt || Date.now();
            chat.hasSummary = Boolean(data.hasSummary);
            chat.messages.splice(previousMessages, 1,
                data.userMessage || optimisticTurn,
                data.assistantMessage || { id: createClientId(), role: 'assistant', text: data.reply, time: Date.now() });
            if (chat.id != null) {
                conversationCache.set(chat.id, chat);
                saveActiveId(chat.id);
            }
            byId('chat-activity-text').textContent = 'Reply received at ' + formattedTime(chat.updatedAt) + '.';
            activity.querySelector('.tutor-dot').hidden = activity.open;
            await loadConversations();
        } catch {
            chat.messages.splice(previousMessages, 1);
            failed.set(key, 'Could not get a reply. Send your message again to retry.');
            if (active === chat && !input.value.trim() && !attachment) {
                input.value = text;
                attachment = attachedFile;
                byId('chat-attachment').hidden = !attachment;
                if (attachment) byId('chat-file-name').textContent = attachment.name;
            }
        } finally {
            pending.delete(key);
            if (active === chat) render();
            else renderHistory();
        }
    }

    form.addEventListener('submit', event => { event.preventDefault(); submit(); });
    input.addEventListener('input', updateComposer);
    input.addEventListener('keydown', event => {
        if (event.key === 'Enter' && !event.shiftKey && !event.isComposing) {
            event.preventDefault();
            form.requestSubmit();
        }
    });
    byId('chat-new').addEventListener('click', openNewChat);
    toggle.addEventListener('click', () => showSidebar(overlay.hidden));
    overlay.addEventListener('click', () => { showSidebar(false); toggle.focus(); });
    document.addEventListener('keydown', event => {
        if (event.key === 'Escape' && !overlay.hidden) { showSidebar(false); toggle.focus(); }
    });
    saved.addEventListener('click', async () => {
        showSaved = !showSaved;
        saved.setAttribute('aria-pressed', String(showSaved));
        if (showSaved) await loadBookmarks();
        else renderHistory();
    });
    if (search) {
        search.addEventListener('input', () => {
            searchQuery = search.value.trim();
            clearTimeout(searchTimer);
            searchTimer = setTimeout(() => loadConversations(searchQuery).catch(() => {}), 250);
        });
    }
    activity.addEventListener('toggle', () => {
        if (activity.open) activity.querySelector('.tutor-dot').hidden = true;
    });
    byId('chat-starters').querySelectorAll('button').forEach(button => {
        button.addEventListener('click', () => {
            input.value = button.textContent;
            updateComposer();
            input.focus();
        });
    });

    byId('chat-attach').addEventListener('click', () => file.click());
    byId('chat-remove-file').addEventListener('click', clearAttachment);
    file.addEventListener('change', async () => {
        const selected = file.files[0];
        if (!selected) return;
        try {
            if (!/\.(txt|md|csv)$/i.test(selected.name) || selected.size > 32000) throw new Error('Invalid file');
            const text = (await selected.text()).trim();
            if (!text || text.includes('\0') || text.length + selected.name.length > 7900) throw new Error('Invalid text');
            if (file.files[0] !== selected) return;
            attachment = { name: selected.name, text };
            byId('chat-file-name').textContent = selected.name;
            byId('chat-attachment').hidden = false;
            setStatus('');
            updateComposer();
        } catch {
            if (file.files[0] !== selected) return;
            clearAttachment();
            setStatus('Choose a non-empty TXT, MD, or CSV file that fits in the message.');
        }
    });

    const Speech = window.SpeechRecognition || window.webkitSpeechRecognition;
    mic.addEventListener('click', () => {
        if (!Speech || !window.isSecureContext) {
            setStatus('Dictation requires a supported browser and HTTPS or localhost.');
            return;
        }
        if (recognition) {
            recognition.stop();
            return;
        }
        const capture = new Speech();
        recognition = capture;
        capture.lang = 'en-US';
        capture.onresult = event => {
            const text = event.results[event.resultIndex][0].transcript;
            input.value = (input.value + ' ' + text).trim().slice(0, 8000);
            updateComposer();
            setStatus('');
        };
        capture.onerror = () => setStatus('Microphone dictation is unavailable. Check your microphone permission.');
        capture.onend = () => {
            recognition = null;
            mic.setAttribute('aria-pressed', 'false');
        };
        try {
            capture.start();
            mic.setAttribute('aria-pressed', 'true');
            setStatus('Listening for English speech…');
        } catch {
            capture.onend();
            setStatus('Could not start dictation.');
        }
    });

    async function init() {
        render();
        const params = new URLSearchParams(window.location.search);
        const word = params.get('word');
        const meaning = params.get('meaning');
        if (word && !input.value) {
            input.value = meaning
                ? `Explain the word "${word}" (${meaning}) with pronunciation tips and 3 natural example sentences.`
                : `Explain the word "${word}" with meaning, pronunciation, and 3 example sentences.`;
            updateComposer();
        }
        try {
            await loadConversations();
            const lastId = readActiveId();
            if (!word && lastId && library.some(item => item.id === lastId)) {
                await openConversationById(lastId);
            }
        } catch {
            setStatus('Could not load saved chat history.');
        }
    }

    init();
})();
