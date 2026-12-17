const exercise = document.querySelector('[data-paged-exercise]');
if (exercise) loadLessonExercise(exercise, exercise.dataset.exerciseUrl);

const audio = document.querySelector('.lesson-audio audio');
const speed = document.querySelector('[data-audio-speed]');
speed?.addEventListener('change', () => {
    audio.playbackRate = Number(speed.value);
});

const transcript = document.getElementById('lesson-transcript');
document.querySelector('[data-open-details]')?.addEventListener('click', () => {
    transcript.open = true;
});
if (!audio && transcript && 'speechSynthesis' in window) {
    const button = document.querySelector('[data-read-transcript]');
    button.hidden = false;
    button.addEventListener('click', () => {
        const utterance = new SpeechSynthesisUtterance(transcript.querySelector('p').textContent);
        utterance.lang = 'en-US';
        speechSynthesis.cancel();
        speechSynthesis.speak(utterance);
    });
}

const video = document.querySelector('.lesson-video');
video?.addEventListener('error', () => {
    const message = document.createElement('p');
    message.className = 'lesson-empty';
    message.setAttribute('role', 'status');
    message.textContent = uiText("Could not play the video. Reload the page to try again.", "Không phát được video. Hãy tải lại trang để thử lại.");
    video.after(message);
}, { once: true });
