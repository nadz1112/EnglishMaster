package com.DACS4.EngMaster.Services;

import com.DACS4.EngMaster.Models.Quizz;

public interface QuizzService {
    Boolean SaveQuizz(Quizz quizz);

    Boolean UpdateQuizz(Quizz updatedquizz, Long needToUpdateQuizzId);

    Boolean DelQuizz(Long id);
}
