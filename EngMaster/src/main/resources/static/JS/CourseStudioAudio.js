(() => {
    const panel = document.getElementById('studio-audio');
    const form = panel.closest('form');
    const file = document.getElementById('audioFile');
    const start = document.getElementById('record-audio');
    const stop = document.getElementById('stop-recording');
    const discard = document.getElementById('discard-audio');
    const preview = document.getElementById('audio-preview');
    const status = document.getElementById('audio-status');
    const save = form.querySelector('button[type="submit"]');
    const maxBytes = Number(panel.dataset.maxBytes);
    let recorder;
    let stream;
    let recording;
    let previewUrl;

    function message(text) {
        status.textContent = text;
        status.hidden = !text;
    }

    function showPreview(blob) {
        if (previewUrl) {
            preview.pause();
            URL.revokeObjectURL(previewUrl);
        }
        previewUrl = blob ? URL.createObjectURL(blob) : null;
        if (previewUrl) {
            preview.src = previewUrl;
        } else {
            preview.removeAttribute('src');
            preview.load();
        }
        preview.hidden = discard.hidden = !previewUrl;
    }

    function setRecordingState(active, canStop = false) {
        start.disabled = file.disabled = discard.disabled = save.disabled = active;
        stop.hidden = !canStop;
        stop.disabled = !canStop;
    }

    function releaseMic() {
        stream?.getTracks().forEach(track => track.stop());
        stream = null;
    }

    file.addEventListener('change', () => {
        const selected = file.files[0];
        recording = null;
        if (selected?.size > maxBytes) {
            file.value = '';
            showPreview(null);
            message(uiText("Audio files can be up to 10 MB. Choose a smaller file.", "Tệp âm thanh tối đa 10 MB. Hãy chọn tệp nhỏ hơn."));
            return;
        }
        showPreview(selected);
        message(selected ? uiText("Selected ", "Đã chọn ") + selected.name + '. Bấm Lưu thay đổi để dùng tệp này.' : '');
    });

    discard.addEventListener('click', () => {
        file.value = '';
        recording = null;
        showPreview(null);
        message(uiText("New file discarded.", "Đã bỏ tệp mới."));
    });

    start.addEventListener('click', async () => {
        if (!window.isSecureContext || !navigator.mediaDevices?.getUserMedia || !window.MediaRecorder) {
            message(uiText("Recording requires a compatible browser and HTTPS or localhost.", "Thu âm cần trình duyệt hỗ trợ và trang chạy qua HTTPS hoặc localhost."));
            return;
        }

        setRecordingState(true);
        message(uiText("Waiting for microphone access…", "Đang chờ quyền truy cập micro…"));
        try {
            stream = await navigator.mediaDevices.getUserMedia({ audio: true });
            const type = ['audio/webm;codecs=opus', 'audio/mp4', 'audio/ogg;codecs=opus']
                .find(candidate => MediaRecorder.isTypeSupported(candidate));
            if (!type) {
                releaseMic();
                message(uiText("This browser does not support the recording format. You can upload a file.", "Trình duyệt này không hỗ trợ định dạng thu âm của trang. Bạn có thể tải tệp lên."));
                setRecordingState(false);
                return;
            }
            recorder = new MediaRecorder(stream, { mimeType: type });
            const chunks = [];
            let size = 0;
            let failure = '';

            recorder.addEventListener('dataavailable', event => {
                size += event.data.size;
                if (size > maxBytes) {
                    failure = uiText("The recording exceeds 10 MB. Record a shorter clip.", "Bản thu vượt 10 MB. Hãy thu một đoạn ngắn hơn.");
                    if (recorder.state !== 'inactive') {
                        recorder.stop();
                    }
                } else if (event.data.size > 0) {
                    chunks.push(event.data);
                }
            });
            recorder.addEventListener('error', () => {
                failure = uiText("Recording was interrupted. Try again.", "Thu âm bị gián đoạn. Hãy thử lại.");
            });
            recorder.addEventListener('stop', () => {
                releaseMic();
                setRecordingState(false);
                if (failure || !chunks.length) {
                    message(failure || uiText("No audio was recorded. Try again.", "Chưa có âm thanh trong bản thu. Hãy thử lại."));
                    return;
                }

                recording = new Blob(chunks, { type: recorder.mimeType || type });
                file.value = '';
                showPreview(recording);
                message(uiText("Recording finished. Preview it, then select Save changes to keep it.", "Đã thu xong. Nghe thử rồi bấm Lưu thay đổi để dùng bản thu này."));
            });
            recorder.start(500);
            preview.pause();
            setRecordingState(true, true);
            message(uiText("Recording… Select Stop recording when finished.", "Đang thu âm… Bấm Dừng thu khi đã xong."));
        } catch (error) {
            releaseMic();
            setRecordingState(false);
            message(error.name === 'NotAllowedError'
                ? uiText("Allow microphone access and try again.", "Hãy cho phép trang sử dụng micro rồi thử lại.")
                : uiText("Could not open the microphone. Check your device or choose a file.", "Không thể mở micro. Kiểm tra thiết bị hoặc chọn tệp từ máy."));
        }
    });

    stop.addEventListener('click', () => {
        if (recorder?.state === 'recording') {
            setRecordingState(true);
            recorder.stop();
        }
    });

    form.addEventListener('formdata', event => {
        if (recording) {
            const extension = recording.type.startsWith('audio/mp4') ? 'm4a'
                : recording.type.startsWith('audio/ogg') ? 'ogg' : 'webm';
            event.formData.set('audioFile', recording, 'ban-thu.' + extension);
        }
    });

    window.addEventListener('pagehide', releaseMic);
})();
