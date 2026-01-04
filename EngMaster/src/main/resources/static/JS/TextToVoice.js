let speech = new SpeechSynthesisUtterance();
let voices = [];
let voiceSelect = document.querySelector("#voiceSelect");
//Web Speech API → SpeechSynthesis cho Text-to-Speech.
// Fetch voices once available
window.speechSynthesis.onvoiceschanged = () => {
    voices = window.speechSynthesis.getVoices();
    // Set the first voice in the list
    speech.voice = voices[0];
    // Populate the dropdown with voices
    voices.forEach((voice, i) => {
        voiceSelect.options[i + 1] = new Option(voice.name, i);
    });
};

// Change the voice when the dropdown is changed
voiceSelect.addEventListener("change", () => {
    speech.voice = voices[voiceSelect.value];
});

// Handle the Speak button click
document.querySelector("#speakButton").addEventListener("click", () => {
    speech.text = document.querySelector("#inputText").value;
    window.speechSynthesis.speak(speech);
});