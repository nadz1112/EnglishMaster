function loadLessonExercises(courseId, lessonId) {
    if (!courseId || !lessonId) {
        return;
    }
    const root = document.getElementById('listeningMaterial').dataset.courseRoot;
    const lessonUrl = root + '/' + encodeURIComponent(courseId) + '/lessons/' + encodeURIComponent(lessonId);
    return Promise.all(['listening', 'reading'].map(skill =>
        loadLessonExercise(document.getElementById(skill + 'Exercise'), lessonUrl + '/exercises/' + skill)));
}

async function loadLessonExercise(container, url) {
    try {
        const response = await fetch(url, { cache: 'no-store' });
        if (!response.ok) {
            throw new Error('Could not load lesson exercise');
        }
        const exercise = await response.json();
        if (!exercise.questions.length) {
            container.replaceChildren();
            return;
        }
        renderLessonExercise(container, url, exercise);
    } catch {
        const message = document.createElement('p');
        message.textContent = uiText("Could not load the questions. Reload the page to try again.", "Không tải được câu hỏi. Hãy tải lại trang để thử lại.");
        container.replaceChildren(message);
    }
}

function renderLessonExercise(container, url, exercise) {
    const material = container.closest('.lesson-material');
    if (material) material.hidden = false;
    const form = document.createElement('form');
    form.className = 'lesson-exercise';
    const paged = container.hasAttribute('data-paged-exercise');
    const title = document.createElement('h4');
    title.textContent = uiText("Multiple-choice questions", "Câu hỏi trắc nghiệm");
    const header = document.createElement('div');
    header.className = 'lesson-exercise-heading';
    header.append(title);
    const score = document.createElement('p');
    score.setAttribute('role', 'status');
    if (exercise.latestScore) {
        score.textContent = uiText("Latest submission · ", "Lần nộp gần nhất · ") + formatLessonScore(exercise.latestScore);
    }
    form.append(header, score);

    const feedback = new Map();
    exercise.questions.forEach((question, index) => {
        const group = document.createElement('fieldset');
        const legend = document.createElement('legend');
        legend.textContent = (index + 1) + '. ' + question.title;
        group.append(legend);
        question.options.forEach((option, optionIndex) => {
            const label = document.createElement('label');
            const input = document.createElement('input');
            input.type = 'radio';
            input.name = String(question.id);
            input.value = optionIndex;
            input.required = !paged;
            label.append(input, String.fromCharCode(65 + optionIndex) + '. ' + option);
            group.append(label);
        });
        const result = document.createElement('p');
        const solution = document.createElement('div');
        solution.className = 'lesson-exercise-solution';
        solution.hidden = true;
        feedback.set(String(question.id), { result, solution });
        group.addEventListener('change', () => {
            result.textContent = '';
            delete result.dataset.feedback;
            solution.hidden = true;
        });
        group.append(result, solution);
        form.append(group);
    });
    const groups = [...form.querySelectorAll('fieldset')];
    const showQuestion = paged ? addLessonQuestionNavigation(header, groups) : null;

    const submit = document.createElement('button');
    submit.type = 'submit';
    submit.className = 'header-btn';
    submit.textContent = uiText("Submit", "Nộp bài");
    form.append(submit);
    container.replaceChildren(form);

    form.addEventListener('submit', async event => {
        event.preventDefault();
        const answers = Object.fromEntries([...new FormData(form)].map(([id, value]) => [id, Number(value)]));
        const unanswered = exercise.questions.findIndex(question => !Object.hasOwn(answers, question.id));
        if (unanswered >= 0 && showQuestion) {
            showQuestion(unanswered);
            groups[unanswered].querySelector('input').focus();
            score.textContent = uiText("Answer every question before submitting.", "Chọn đáp án cho tất cả câu hỏi trước khi nộp bài.");
            return;
        }
        const revision = exercise.revision;
        submit.disabled = true;
        form.querySelectorAll('fieldset').forEach(group => group.disabled = true);
        score.textContent = uiText("Grading…", "Đang chấm bài…");
        try {
            const response = await fetch(url, {
                method: 'POST',
                headers: {'Content-Type': 'application/json'},
                body: JSON.stringify({ revision, answers })
            });
            if (response.status === 409) {
                await loadLessonExercise(container, url);
                const status = container.querySelector('[role="status"]');
                if (status) {
                    status.textContent = uiText("The questions have changed. Try the updated exercise.", "Câu hỏi vừa được cập nhật. Hãy làm lại theo nội dung mới.");
                }
                return;
            }
            if (!response.ok) {
                throw new Error('Grading failed');
            }
            const result = await response.json();
            score.textContent = formatLessonScore(result.score);
            for (const [id, correct] of Object.entries(result.feedback)) {
                const { result: status, solution } = feedback.get(id);
                status.textContent = correct ? uiText("Correct", "Đúng") : uiText("Incorrect", "Chưa đúng");
                status.dataset.feedback = correct ? 'correct' : 'incorrect';
                const answer = result.solutions?.[id];
                if (answer) {
                    const heading = document.createElement('strong');
                    heading.textContent = uiText("Correct answer · ", "Đáp án đúng · ") + answer.option + '. ' + answer.answer;
                    solution.replaceChildren(heading);
                    if (answer.explanation) {
                        const explanation = document.createElement('p');
                        explanation.textContent = answer.explanation;
                        solution.append(explanation);
                    }
                    solution.hidden = false;
                }
            }
        } catch {
            score.textContent = uiText("Could not grade the exercise. Try submitting again.", "Chưa chấm được bài. Hãy thử nộp lại.");
        } finally {
            submit.disabled = false;
            form.querySelectorAll('fieldset').forEach(group => group.disabled = false);
        }
    });
}

function addLessonQuestionNavigation(header, groups) {
    let current = 0;
    const navigation = document.createElement('div');
    navigation.className = 'lesson-question-nav';
    const position = document.createElement('span');
    position.setAttribute('aria-live', 'polite');
    navigation.append(position);
    const buttons = [-1, 1].map(step => {
        const button = document.createElement('button');
        button.type = 'button';
        button.textContent = step < 0 ? '‹' : '›';
        button.setAttribute('aria-label', step < 0 ? uiText("Previous question", "Câu trước") : uiText("Next question", "Câu tiếp theo"));
        button.addEventListener('click', () => showQuestion(current + step));
        navigation.append(button);
        return button;
    });
    header.append(navigation);
    function showQuestion(index) {
        current = index;
        groups.forEach((group, offset) => group.hidden = offset !== current);
        position.textContent = uiText("Question ", "Câu ") + (current + 1) + ' / ' + groups.length;
        buttons[0].disabled = current === 0;
        buttons[1].disabled = current === groups.length - 1;
    }
    showQuestion(0);
    return showQuestion;
}

function formatLessonScore(score) {
    return score.correct + '/' + score.total + uiText(" correct (", " câu đúng (") + Math.round(100 * score.correct / score.total) + '%)';
}
