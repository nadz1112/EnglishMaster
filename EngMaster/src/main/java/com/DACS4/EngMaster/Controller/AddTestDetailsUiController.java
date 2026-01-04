package com.DACS4.EngMaster.Controller;

import com.DACS4.EngMaster.Models.Quizz;
import com.DACS4.EngMaster.Models.Test;
import com.DACS4.EngMaster.Services.QuizzServiceImp;
import jakarta.servlet.http.HttpSession;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.ResponseBody;

import java.util.HashMap;
import java.util.Map;

@Controller
public class AddTestDetailsUiController {
    private final QuizzServiceImp quizzServiceImp;
    private Map<String, String> response = new HashMap<>();

    @Autowired
    public AddTestDetailsUiController(QuizzServiceImp quizzServiceImp) {

        this.quizzServiceImp = quizzServiceImp;
    }

    @RequestMapping(value = "/Addquizz", method = RequestMethod.POST)
    @ResponseBody
    public Map<String, String> SaveQuizz(@RequestBody Quizz quizz, HttpSession httpsession) {
        Test test = (Test) httpsession.getAttribute("Test");

        System.out.println("Quizz in SaveQuizz"+quizz);

        quizz.setTest(test);

        if(quizzServiceImp.SaveQuizz(quizz))
        {

            httpsession.setAttribute("Quizz",quizz);

            response.put("Response","True");

            response.put("Quizz_id",quizz.getId().toString());
            response.put("Title",quizz.getTitle());
            response.put("Quizz_Number", quizz.getNum().toString());
            response.put("Quizz_answer_A", quizz.getAnswerA());
            response.put("Quizz_answer_B", quizz.getAnswerB());
            response.put("Quizz_answer_C", quizz.getAnswerC());
            response.put("Quizz_answer_D", quizz.getAnswerD());
            response.put("Quizz_correct_answer", quizz.getCorrectAnswer());

        }
        else
        {
            response.put("Response","Error");
        }

        return response;
    }

}


