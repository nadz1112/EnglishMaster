package com.DA.EngMaster.Controller;

import com.DA.EngMaster.Models.Test;
import com.DA.EngMaster.Services.CourseOwnershipGuard;
import com.DA.EngMaster.Services.TestServiceImp;
import jakarta.servlet.http.HttpSession;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;
@Controller
public class EditTestUiController {
    private final TestServiceImp testServiceImp;
    private final CourseOwnershipGuard ownership;

    @Autowired
    public EditTestUiController(TestServiceImp testServiceImp, CourseOwnershipGuard ownership)
    {
        this.testServiceImp = testServiceImp;
        this.ownership = ownership;
    }

    @RequestMapping(value = "/EditTest", method = RequestMethod.PUT)
    @ResponseBody
    public Map<String,String> EditTest(@RequestBody(required = false) Test UpdatedTest, HttpSession httpsession)
    {
        ownership.requireOwnedTest(UpdatedTest == null ? null : UpdatedTest.getId(), httpsession);
        Map<String, String> response = new HashMap<>();
        Test test = testServiceImp.EditTest(UpdatedTest, UpdatedTest.getId());
        if(test != null )
        {

            httpsession.setAttribute("Test",test);

            response.put("Test_id",test.getId().toString());
            response.put("Test_name",test.getTestName());
            response.put("Test_num", test.getTestNumber() != null ? test.getTestNumber().toString() : "");

            response.put("Response", "True");
        }
        else
        {
            response.put("Response","Error");
        }

        return response;
    }

    @RequestMapping(value = "/Deltest/{id}", method = RequestMethod.DELETE)
    @ResponseBody
    public Map<String,String> DelTest(@PathVariable Long id, Model model, HttpSession httpsession) {
        ownership.requireOwnedTest(id, httpsession);
        Map<String, String> response = new HashMap<>();
        if(testServiceImp.DelTest(id))
        {
            response.put("Response","True");
        }
        return response;
    }

    @RequestMapping(value = "/OpenEditTestDetail/{id}", method = RequestMethod.GET)
    @ResponseBody
    public ResponseEntity<Test> OpenEditSessionDetails(@PathVariable Long id, Model model, HttpSession httpsession) {
        Test test = ownership.requireOwnedTest(id, httpsession);
        model.addAttribute("Test",test);
        return ResponseEntity.ok(test);
    }
}
