package com.DA.EngMaster.Services;

import com.DA.EngMaster.Models.Quizz;

public interface QuizzService {
    Boolean SaveQuizz(Quizz quizz);

    Boolean UpdateQuizz(Quizz updatedquizz, Long needToUpdateQuizzId);

    Boolean DelQuizz(Long id);
}
