package com.DACS4.EngMaster.Controller;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class HomePageController {

    @GetMapping("/HomePage")
    public String homepage() {
        // Spring Boot sẽ tự tìm file templates/HomePage/homepage.html
        return "HomePage/homepage";
    }
}
