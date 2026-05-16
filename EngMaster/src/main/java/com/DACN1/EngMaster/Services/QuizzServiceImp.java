package com.DACS4.EngMaster.Services;

import com.DACS4.EngMaster.Models.Quizz;
import com.DACS4.EngMaster.Repository.QuizzRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.Optional;

@Service
public class QuizzServiceImp implements QuizzService {
    private final QuizzRepository repo;

    @Autowired
    public QuizzServiceImp(QuizzRepository repo) {
        this.repo = repo;
    }

    @Override
    public Boolean SaveQuizz(Quizz quizz) {
        try {
            System.out.println("Saved quizz: "+quizz);
            repo.save(quizz);
            return true;
        }
        catch (Exception e)
        {
            System.out.println("Error Saving quizz");
            e.printStackTrace();
            return false;
        }
    }

    @Override
    public Boolean UpdateQuizz(Quizz updatedquizz, Long needToUpdateQuizzId) {

            try {
                Optional<Quizz> NeedToUpdateQuizz = repo.findById(needToUpdateQuizzId);
                if (NeedToUpdateQuizz.isPresent()) {

                    Quizz needToUpdateQuizz = NeedToUpdateQuizz.get();

                    needToUpdateQuizz.setTitle(updatedquizz.getTitle());
                    needToUpdateQuizz.setNum(updatedquizz.getNum());
                    needToUpdateQuizz.setAnswerA(updatedquizz.getAnswerA());
                    needToUpdateQuizz.setAnswerB(updatedquizz.getAnswerB());
                    needToUpdateQuizz.setAnswerC(updatedquizz.getAnswerC());
                    needToUpdateQuizz.setAnswerD(updatedquizz.getAnswerD());
                    needToUpdateQuizz.setCorrectAnswer(updatedquizz.getCorrectAnswer());


                    repo.save(needToUpdateQuizz);
                    return true;
                }
                else
                    return false;
            }
            catch (Exception e)
            {
                e.printStackTrace();
                return false;
            }
        }

    @Override
    public Boolean DelQuizz(Long id){
        try{

            if (repo.existsById(id)) {
                repo.deleteById(id);
                return true;
            }
            else {
                return false; // Vocab with the given ID doesn't exist
            }
        }
        catch (Exception e)
        {
            e.printStackTrace();
            return false;
        }
    }

}
