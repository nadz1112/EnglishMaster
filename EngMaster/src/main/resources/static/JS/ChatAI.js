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
    const activity = byId('chat-activity');
    const toggle = byId('chat-history-toggle');
    const overlay = byId('chat-overlay');
    const storageKey = 'masterenglish.ai-tutor.' + app.dataset.account;
    const pending = new Set();
    const failed = new Map();
    const restored = restore();
    let library = restored.chats;
    let active = library.find(chat => chat.id === restored.activeId) || library[0] || newChat();
    let attachment;
    let showSaved = false;
    let recognition;

    const symbols = {
        bot: 'robot', user: 'user', check: 'check', comment: 'comment',
        like: 'thumbs-up', dislike: 'thumbs-down', copy: 'copy', bookmark: 'bookmark', share: 'share-nodes'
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

    function restore() {
        try {
            const data = JSON.parse(localStorage.getItem(storageKey));
            return {
                activeId: data?.activeId,
                chats: Array.isArray(data?.chats) ? data.chats.filter(chat => Array.isArray(chat?.messages)) : []
            };
        } catch {
            return { chats: [] };
        }
    }

    function persist() {
        try {
            localStorage.setItem(storageKey, JSON.stringify({ activeId: active.id, chats: library }));
        } catch {
            setStatus('Your browser could not save this chat history.');
        }
    }

    function newChat() {
        return { id: createId(), title: '', updated: Date.now(), messages: [] };
    }

    function createId() {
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

    function renderHistory() {
        history.replaceChildren();
        const latest = [...library].sort((a, b) => b.updated - a.updated);
        if (showSaved) {
            const bookmarks = latest.flatMap(chat => chat.messages.filter(turn => turn.saved)
                .map(turn => ({ chat, turn })));
            if (!bookmarks.length) history.append(element('p', '', 'No bookmarked replies yet.'));
            for (const { chat, turn } of bookmarks) {
                addHistoryButton(chat, turn.text.replace(/\s+/g, ' ').slice(0, 72), turn.id);
            }
            return;
        }
        if (!latest.length) history.append(element('p', '', 'New conversations will appear here.'));
        let previousGroup;
        for (const chat of latest) {
            const group = dateGroup(chat.updated);
            if (group !== previousGroup) {
                history.append(element('p', 'history-date', group));
                previousGroup = group;
            }
            addHistoryButton(chat, chat.title);
        }
    }

    function addHistoryButton(chat, label, messageId) {
        const button = element('button');
        button.type = 'button';
        button.append(icon(messageId ? 'bookmark' : 'comment'), element('span', '', label));
        button.title = label;
        if (chat.id === active.id && !messageId) button.setAttribute('aria-current', 'true');
        button.addEventListener('click', () => openChat(chat, messageId));
        history.append(button);
    }

    function showSidebar(open) {
        app.classList.toggle('is-history-open', open);
        toggle.setAttribute('aria-expanded', String(open));
        overlay.hidden = !open;
        if (open) byId('chat-new').focus();
    }

    function openChat(chat, messageId) {
        recognition?.stop();
        active = chat;
        input.value = '';
        clearAttachment();
        showSidebar(false);
        render();
        persist();
        if (messageId) {
            messages.querySelectorAll('[data-message-id]').forEach(node => {
                if (node.dataset.messageId === messageId) node.scrollIntoView({ block: 'center' });
            });
        } else {
            input.focus();
        }
    }

    function render() {
        setStatus(failed.get(active.id) || '');
        renderHistory();
        renderConversation();
        updateComposer();
    }

    function renderConversation() {
        messages.replaceChildren();
        messages.append(renderMessage({ role: 'assistant',
            text: 'Hello! I’m your AI Tutor. How can I help you with your English today?' }));
        for (const turn of active.messages) messages.append(renderMessage(turn));
        if (pending.has(active.id)) {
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
            if (turn.attachment) {
                bubble.append(element('p', 'tutor-message-meta', 'Attached: ' + turn.attachment.name));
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
        if (!fromUser && turn.id) body.append(messageActions(turn));
        row.append(avatar, body);
        return row;
    }

    function messageActions(turn) {
        const actions = element('div', 'tutor-message-actions');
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
                button.addEventListener('click', () => {
                    if (name === 'bookmark') {
                        turn.saved = !turn.saved;
                        renderHistory();
                        setStatus(turn.saved ? 'Reply bookmarked.' : 'Bookmark removed.');
                    } else {
                        turn.vote = turn.vote === name ? null : name;
                        actions.querySelectorAll('[data-vote]').forEach(other =>
                            other.setAttribute('aria-pressed', String(other.dataset.vote === turn.vote)));
                    }
                    pressed();
                    persist();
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

    function fullText(turn) {
        return turn.attachment ? turn.text + '\n\nAttached text (' + turn.attachment.name + '):\n' + turn.attachment.text : turn.text;
    }

    function updateComposer() {
        input.style.height = 'auto';
        input.style.height = Math.min(input.scrollHeight, 124) + 'px';
        send.disabled = (!input.value.trim() && !attachment) || pending.has(active.id);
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
        if ((!text && !attachment) || pending.has(chat.id)) return;
        const turn = { id: createId(), role: 'user', text, attachment, time: Date.now() };
        const content = fullText(turn).trim();
        if (content.length > 8000) {
            setStatus('Message and attachment must fit within 8,000 characters.');
            return;
        }
        const last = chat.messages.at(-1);
        const retry = failed.has(chat.id) && last?.role === 'user' && fullText(last).trim() === content;
        const prior = retry ? chat.messages.slice(0, -1) : chat.messages;
        const context = prior.slice(-8).map(item => ({ role: item.role, text: fullText(item).slice(0, 2000) }));
        if (!chat.messages.length) {
            chat.title = (text || attachment.name).replace(/\s+/g, ' ').slice(0, 72);
            library = [chat, ...library].slice(0, 30);
        }
        if (!retry) chat.messages.push(turn);
        chat.updated = turn.time;
        input.value = '';
        clearAttachment();
        failed.delete(chat.id);
        pending.add(chat.id);
        persist();
        render();
        try {
            const response = await fetch(app.dataset.chatUrl, {
                method: 'POST',
                headers: { 'Content-Type': 'application/json' },
                body: JSON.stringify({ message: content, history: context }),
                signal: AbortSignal.timeout(60000)
            });
            if (!response.ok) throw new Error('Chat request failed');
            const data = await response.json();
            if (typeof data.reply !== 'string' || !data.reply.trim()) throw new Error('Empty reply');
            chat.messages.push({ id: createId(), role: 'assistant', text: data.reply, time: Date.now() });
            chat.updated = Date.now();
            byId('chat-activity-text').textContent = 'Reply received at ' + formattedTime(chat.updated) + '.';
            activity.querySelector('.tutor-dot').hidden = activity.open;
        } catch {
            failed.set(chat.id, 'Could not get a reply. Send your message again to retry.');
            if (active === chat && !input.value.trim() && !attachment) {
                input.value = text;
                attachment = turn.attachment;
                byId('chat-attachment').hidden = !attachment;
                if (attachment) byId('chat-file-name').textContent = attachment.name;
            }
        } finally {
            pending.delete(chat.id);
            persist();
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
    byId('chat-new').addEventListener('click', () => openChat(newChat()));
    toggle.addEventListener('click', () => showSidebar(overlay.hidden));
    overlay.addEventListener('click', () => { showSidebar(false); toggle.focus(); });
    document.addEventListener('keydown', event => {
        if (event.key === 'Escape' && !overlay.hidden) { showSidebar(false); toggle.focus(); }
    });
    saved.addEventListener('click', () => {
        showSaved = !showSaved;
        saved.setAttribute('aria-pressed', String(showSaved));
        renderHistory();
    });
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

    render();
})();
