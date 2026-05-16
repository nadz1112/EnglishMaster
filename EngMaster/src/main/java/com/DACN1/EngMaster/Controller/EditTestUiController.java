package com.DACS4.EngMaster.Controller;

import com.DACS4.EngMaster.Models.Test;
import com.DACS4.EngMaster.Services.TestServiceImp;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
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
    private final Map<String,String> response = new HashMap<>();

    @Autowired
    public EditTestUiController(TestServiceImp testServiceImp)
    {
        this.testServiceImp = testServiceImp;


    }

    @RequestMapping(value = "/EditTest", method = RequestMethod.PUT)
    @ResponseBody
    public Map<String,String> EditTest(@RequestBody Test UpdatedTest, HttpSession httpsession)
    {

        System.out.println("Updated test: "+UpdatedTest);
        Test test = testServiceImp.EditTest(UpdatedTest, UpdatedTest.getId());
        if(test != null )
        {

            httpsession.setAttribute("Test",test);

            response.put("Test_id",test.getId().toString());
            response.put("Test_name",test.getTestName());
            response.put("Test_num",test.getTestNumber().toString());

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
    public Map<String,String> DelTest(@PathVariable Long id, Model model) {

        if(testServiceImp.DelTest(id))
        {
            response.put("Response","True");
        }
        return response;
    }

    @RequestMapping(value = "/OpenEditTestDetail/{id}", method = RequestMethod.GET)
    @ResponseBody
    public ResponseEntity<Test> OpenEditSessionDetails(@PathVariable Long id, Model model) {

        Test test = testServiceImp.FindTest(id);
        System.out.println("Test in Edit Test Ui Controller: " +test);
        model.addAttribute("Test",test);

        ObjectMapper mapper = new ObjectMapper();
        try {
            String json = mapper.writeValueAsString(test);
            System.out.println("Serialized JSON: " + json);
        } catch (JsonProcessingException e) {
            e.printStackTrace();
        }

        return ResponseEntity.ok(test);
    }
}
