let form = document.querySelector("#voiceToTextForm");
let listenButton = document.querySelector("#listenButton");
let speakButton = document.querySelector("#speakButton");
// su dung web speech API (SpeechRecognition)
let sr = window.webkitSpeechRecognition || window.SpeechRecognition; // webkitSpeechRecognition for Chrome and SpeechRecognition for other browsers
let spRec = new sr();

spRec.continuous = false;
spRec.interimResults = true;

// Listen button event
listenButton.addEventListener("click", e => {
    e.preventDefault();  // Prevent any default form submission behavior
    let selectedLanguage = form.querySelector("#language").value;
    setRecognitionLanguage(selectedLanguage);
    spRec.start();
});

// Speak button doesn't trigger speech recognition, as it's handled by a link
// This button will just navigate to the Text-to-Voice page.
speakButton.addEventListener("click", e => {
    // The button's <a> tag will naturally navigate to the given href, so no need to handle further logic here.
});

// When recognition result is available
spRec.onresult = res => {
    let text = Array.from(res.results)
        .map(r => r[0])
        .map(txt => txt.transcript)
        .join("");
    form.querySelector("textarea").value = text;
};

function setRecognitionLanguage(language) {
    spRec.lang = language || 'en';  // Default to English if no language is selected
}
