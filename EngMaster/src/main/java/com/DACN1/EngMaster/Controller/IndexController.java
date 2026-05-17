package com.DACN1.EngMaster.Controller;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class IndexController {
    @GetMapping("/")
    public String indexHtml() {
        return "HomePage/homepage";
    }

    @GetMapping("/homepage.html")
    public String index() {
        return "HomePage/homepage"; // Path to the HTML file within `resources/templates`
    }
    @GetMapping("/about.html")
    public String about() {
        return "HomePage/about"; // Path to the HTML file within `resources/templates`
    }
    @GetMapping("/contact.html")
    public String contact() {
        return "HomePage/contact"; // Path to the HTML file within `resources/templates`
    }
    @GetMapping("/feature.html")
    public String feature() {
        return "HomePage/feature"; // Path to the HTML file within `resources/templates`
    }
    @GetMapping("/method.html")
    public String method() {
        return "HomePage/method"; // Path to the HTML file within `resources/templates`
    }
    @GetMapping("/testimonial.html")
    public String testimonial() {
        return "HomePage/testimonial"; // Path to the HTML file within `resources/templates`
    }
}
