package com.DACN1.EngMaster.Services;

import com.DACN1.EngMaster.Models.Quizz;

public interface QuizzService {
    Boolean SaveQuizz(Quizz quizz);

    Boolean UpdateQuizz(Quizz updatedquizz, Long needToUpdateQuizzId);

    Boolean DelQuizz(Long id);
}
