package com.DA.EngMaster.Controller;

import com.DA.EngMaster.Models.Quizz;
import com.DA.EngMaster.Models.Test;
import com.DA.EngMaster.Services.CourseOwnershipGuard;
import com.DA.EngMaster.Services.QuizzServiceImp;
import jakarta.servlet.http.HttpSession;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;

@Controller
public class EditTestDetailsUiController {
    private final QuizzServiceImp quizzServiceImp;
    private final CourseOwnershipGuard ownership;

    @Autowired
    public EditTestDetailsUiController(QuizzServiceImp quizzServiceImp, CourseOwnershipGuard ownership)
    {
        this.quizzServiceImp = quizzServiceImp;
        this.ownership = ownership;
    }

    @RequestMapping(value = "/Editquizz", method = RequestMethod.PUT)
    @ResponseBody
    public Map<String, String> EditQuizz(@RequestBody(required = false) Quizz Updatedquizz, HttpSession httpsession) {
        ownership.requireOwnedQuizz(Updatedquizz == null ? null : Updatedquizz.getId(), httpsession);
        Test test = (Test) httpsession.getAttribute("Test");
        Map<String, String> response = new HashMap<>();

        if (quizzServiceImp.UpdateQuizz(Updatedquizz, Updatedquizz.getId())) {

            response.put("Response", "True");
            response.put("Quizz_id",Updatedquizz.getId().toString());
            response.put("Title",Updatedquizz.getTitle());
            response.put("Quizz_Number", Updatedquizz.getNum() != null ? Updatedquizz.getNum().toString() : "");
            response.put("Quizz_answer_A", Updatedquizz.getAnswerA());
            response.put("Quizz_answer_B", Updatedquizz.getAnswerB());
            response.put("Quizz_answer_C", Updatedquizz.getAnswerC());
            response.put("Quizz_answer_D", Updatedquizz.getAnswerD());
            response.put("Quizz_right_answer", Updatedquizz.getCorrectAnswer());
            if (test != null && test.getId() != null) {
                response.put("Quizz_test_Id", test.getId().toString());
            }
        }

        return response;
    }
    @RequestMapping(value = "/Delquizz/{id}", method = RequestMethod.DELETE)
    @ResponseBody
    public Map<String, String> DelVocab(@PathVariable Long id, HttpSession httpsession) {
        ownership.requireOwnedQuizz(id, httpsession);
        Map<String, String> response = new HashMap<>();
        if(quizzServiceImp.DelQuizz(id))
        {
            response.put("Response","True");
        }
        return response;
    }

}
