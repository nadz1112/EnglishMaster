package com.DACS4.EngMaster.Controller;

import com.DACS4.EngMaster.Models.*;
import com.DACS4.EngMaster.Models.Quizz;
import com.DACS4.EngMaster.Models.Test;
import com.DACS4.EngMaster.Services.QuizzServiceImp;
import jakarta.servlet.http.HttpSession;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;

@Controller
public class EditTestDetailsUiController {
    private final QuizzServiceImp quizzServiceImp;
    private final Map<String,String> response = new HashMap<>();

    @Autowired
    public EditTestDetailsUiController(QuizzServiceImp quizzServiceImp)
    {
        this.quizzServiceImp = quizzServiceImp;


    }

    @RequestMapping(value = "/Editquizz", method = RequestMethod.PUT)
    @ResponseBody
    public Map<String, String> EditQuizz(@RequestBody Quizz Updatedquizz, HttpSession httpsession) {
        Test test = (Test) httpsession.getAttribute("Test");

        if (quizzServiceImp.UpdateQuizz(Updatedquizz, Updatedquizz.getId())) {

            response.put("Response", "True");
            response.put("Quizz_id",Updatedquizz.getId().toString());
            response.put("Title",Updatedquizz.getTitle());
            response.put("Quizz_Number", Updatedquizz.getNum().toString());
            response.put("Quizz_answer_A", Updatedquizz.getAnswerA());
            response.put("Quizz_answer_B", Updatedquizz.getAnswerB());
            response.put("Quizz_answer_C", Updatedquizz.getAnswerC());
            response.put("Quizz_answer_D", Updatedquizz.getAnswerD());
            response.put("Quizz_right_answer", Updatedquizz.getCorrectAnswer());
            response.put("Quizz_test_Id",test.getId().toString());
        }

        return response;
    }
    @RequestMapping(value = "/Delquizz/{id}", method = RequestMethod.DELETE)
    @ResponseBody
    public Map<String, String> DelVocab(@PathVariable Long id) {
        System.out.println("Id to delete from del quizz: " + id);
        if(quizzServiceImp.DelQuizz(id))
        {
            response.put("Response","True");
        }
        return response;
    }

}
