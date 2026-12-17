package com.DA.EngMaster.Controller;

import com.DA.EngMaster.Models.Quizz;
import com.DA.EngMaster.Models.Test;
import com.DA.EngMaster.Services.CourseOwnershipGuard;
import com.DA.EngMaster.Services.QuizzServiceImp;
import jakarta.servlet.http.HttpSession;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.server.ResponseStatusException;

import java.util.HashMap;
import java.util.Map;

@Controller
public class AddTestDetailsUiController {
    private final QuizzServiceImp quizzServiceImp;
    private final CourseOwnershipGuard ownership;

    @Autowired
    public AddTestDetailsUiController(QuizzServiceImp quizzServiceImp, CourseOwnershipGuard ownership) {
        this.quizzServiceImp = quizzServiceImp;
        this.ownership = ownership;
    }

    @RequestMapping(value = "/Addquizz", method = RequestMethod.POST)
    @ResponseBody
    public Map<String, String> SaveQuizz(@RequestBody Quizz quizz, HttpSession httpsession) {
        ownership.requireLecturer(httpsession);
        Test rawTest = (Test) httpsession.getAttribute("Test");
        if (rawTest == null || rawTest.getId() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Chưa chọn bài kiểm tra.");
        }
        Test test = ownership.requireOwnedTest(rawTest.getId(), httpsession);

        Map<String, String> response = new HashMap<>();
        quizz.setTest(test);

        if(quizzServiceImp.SaveQuizz(quizz))
        {

            httpsession.setAttribute("Quizz",quizz);

            response.put("Response","True");

            response.put("Quizz_id",quizz.getId().toString());
            response.put("Title",quizz.getTitle());
            response.put("Quizz_Number", quizz.getNum() != null ? quizz.getNum().toString() : "");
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


