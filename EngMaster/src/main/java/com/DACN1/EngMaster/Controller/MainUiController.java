package com.DACN1.EngMaster.Controller;

import com.DACN1.EngMaster.Models.Course;
import com.DACN1.EngMaster.Models.User;
import com.DACN1.EngMaster.Repository.UserRepository;
import jakarta.servlet.http.HttpSession;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;

@Controller
@RequestMapping("/MainUI")
public class MainUiController {

    @Autowired
    private UserRepository repo;
    private String role;

    @GetMapping("/FormLec")
    public String openForm(Model model, HttpSession session)
    {
        User user = (User) session.getAttribute("User");
        model.addAttribute("User",user);
        session.setAttribute("User",user);
        System.out.println("User in main ui /FormLec "+ user);
        return "MainUI/FormLec" ;
    }
    @GetMapping("/MakeCourse")
    public String openMakeCourse(Model model, HttpSession session)
    {
        User user = (User) session.getAttribute("User");
        Course course = new Course();

        model.addAttribute("Course",course);
        model.addAttribute("User",user);

        session.setAttribute("Course",course);
        session.setAttribute("User",user);

        System.out.println("User in main ui /MakeCourse "+ user);


        return "MainUI/MakeCourse" ;
    }

    @GetMapping("/ManageCourse")
    public String openManageCourse(Model model, HttpSession session)
    {
        User user = (User) session.getAttribute("User");
        model.addAttribute("User",user);

        session.setAttribute("User",user);

        System.out.println("User in main ui /ManageCourse "+ user);


        return "MainUI/ManageCourse" ;
    }



    @GetMapping
    public String mainUI(Model model, HttpSession session)
    {
        User User = (User) session.getAttribute("User");
        System.out.println("User in main ui "+ User);
        System.out.println("model in main ui "+model);
        if (model == null)
        {
            return "User/LogIn";
        }
        else {
            model.addAttribute(User);
            return "MainUI/MainUI";
        }
    }

    @GetMapping("/ViewCourse")
    public String openViewCourse(Model model, HttpSession session)
    {
        User user = (User) session.getAttribute("User");
        model.addAttribute("User",user);

        session.setAttribute("User",user);

        System.out.println("User in main ui /ManageCourse "+ user);


        return "MainUI/ViewCourse" ;
    }

    @GetMapping("/ViewCourseDetails")
    public String openViewCourseDetail(Model model, HttpSession session)
    {
        User user = (User) session.getAttribute("User");
        model.addAttribute("User",user);
        Course course =  (Course) session.getAttribute("Course");

        session.setAttribute("User",user);
        session.setAttribute("Course",course);


        System.out.println("User in main ui /ViewCourseDetails "+ user);
        System.out.println("User in main ui /ViewCourseDetails "+ course);

        return "MainUI/ViewCourseDetails" ;
    }


    @GetMapping("/ViewEnrolledCourse")
    public String openViewEnrolledCourse(Model model, HttpSession session)
    {
        User user = (User) session.getAttribute("User");
        model.addAttribute("User",user);

        session.setAttribute("User",user);

        System.out.println("User in main ui /ManageCourse "+ user);

        return "MainUI/ViewEnrolledCourse" ;
    }

    @GetMapping("/ViewEnrolledCourseDetails")
    public String openViewEnrolledCourseDetails(Model model, HttpSession session)
    {
        User user = (User) session.getAttribute("User");
        model.addAttribute("User",user);

        session.setAttribute("User",user);

        System.out.println("User in main ui /ManageCourse "+ user);

        return "MainUI/ViewEnrolledCourseDetails" ;
    }

    @GetMapping("/CheckVocab")
    public String openCheckVocab(Model model, HttpSession session)
    {
        User user = (User) session.getAttribute("User");
        model.addAttribute("User",user);
        session.setAttribute("User",user);

        return "MainUI/CheckVocab" ;
    }

    @GetMapping("/CheckGrammar")
    public String openCheckGrammar(Model model, HttpSession session)
    {
        User user = (User) session.getAttribute("User");
        model.addAttribute("User",user);
        session.setAttribute("User",user);

        return "MainUI/CheckGrammar" ;
    }
    @GetMapping("/ChatAI")
    public String openChatWithAi(Model model, HttpSession session)
    {
        User user = (User) session.getAttribute("User");
        model.addAttribute("User",user);
        session.setAttribute("User",user);

        return "MainUI/ChatAI" ;
    }

    @GetMapping("/TextToVoice")
    public String OpenTextToVoice(Model model, HttpSession session)
    {
        User user = (User) session.getAttribute("User");
        model.addAttribute("User",user);
        session.setAttribute("User",user);

        return "MainUI/TextToVoice" ;
    }

    @GetMapping("/VoiceToText")
    public String OpenVoiceToText(Model model, HttpSession session)
    {
        User user = (User) session.getAttribute("User");
        model.addAttribute("User",user);
        session.setAttribute("User",user);

        return "MainUI/VoiceToText" ;
    }

    @GetMapping("/AdminPage")
    public String OpenAdminPage(Model model, HttpSession session)
    {
        User user = (User) session.getAttribute("User");
        model.addAttribute("User",user);
        session.setAttribute("User",user);

        return "MainUI/AdminPage" ;
    }

    @GetMapping("/ManageAccount")
    public String OpenManageAccount(Model model, HttpSession session)
    {
        User user = (User) session.getAttribute("User");
        model.addAttribute("User",user);
        session.setAttribute("User",user);

        return "MainUI/ManageAccount" ;
    }
    @GetMapping("/ViewScore")
    public String OpenViewScore(Model model, HttpSession session)
    {
        User user = (User) session.getAttribute("User");
        model.addAttribute("User",user);
        session.setAttribute("User",user);

        return "MainUI/ViewScore" ;
    }

    @GetMapping("/Logout")
    public String logout(HttpSession session) {
        session.invalidate(); // Xóa session user hiện tại
        return "redirect:/HomePage"; // Quay lại trang homepage
    }



}
