package com.DACS4.EngMaster.Controller;

import com.DACS4.EngMaster.Models.BecomeLecRequest;
import com.DACS4.EngMaster.Models.User;
import com.DACS4.EngMaster.Services.RequestServiceImp;
import jakarta.servlet.http.HttpSession;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@RestController

public class LecturerApplicationController {

    @Autowired
    private RequestServiceImp RequestServiceImp;



    @PostMapping("/BecomeLec")
    public ResponseEntity<String> applyLecturer(HttpSession httpSession,

            @RequestParam("fullName") String fullName,
            @RequestParam("email") String email,
            @RequestParam("phone") String phone,
            @RequestParam("degree") String degree,
            @RequestParam("experience") int experience,
            @RequestParam("cv") MultipartFile cv,
            @RequestParam("coverLetter") String coverLetter)
    {

        try {
            User user = (User) httpSession.getAttribute("User");
            System.out.println("User in Become Lec: " + user);
            // Delegate to the service to handle the application logic
            if(RequestServiceImp.saveRequest(fullName, email, phone, degree, experience, cv, coverLetter,user.getId()))
            {

                // Send confirmation or notification email if needed
                return ResponseEntity.ok("Application received successfully!");
            }
        } catch (Exception e) {
            e.printStackTrace();
            return ResponseEntity.status(500).body("An error occurred while processing your application.");
        }
        return ResponseEntity.status(500).body("An error occurred while processing your application.");
    }


    // GET endpoint to fetch all lecturer applications
    @GetMapping("/GetRequest")
    public ResponseEntity<List<BecomeLecRequest>> getAllApplications() {

        List<BecomeLecRequest> applications = RequestServiceImp.getRequest();
        System.out.println("Request: "+applications);
        return ResponseEntity.ok(applications);
    }

    @PostMapping("/AcceptRequest/{applicationId}")
    public ResponseEntity<String> AcceptRequest(@PathVariable Long applicationId, HttpSession httpSession) {
        User user = (User) httpSession.getAttribute("User");
        boolean isAccepted = RequestServiceImp.acceptApplication(applicationId,user.getId());
        if (isAccepted) {
            return ResponseEntity.ok("Application accepted successfully.");
        } else {
            return ResponseEntity.status(404).body("Application not found.");
        }
    }

    // Endpoint to delete an application (DELETE request)
    @DeleteMapping("/DeleteRequest/{applicationId}")
    public ResponseEntity<String> DeleteRequest(@PathVariable Long applicationId, HttpSession httpSession) {
        User user = (User) httpSession.getAttribute("User");
        boolean isDeleted = RequestServiceImp.deleteApplication(applicationId);
        if (isDeleted) {
            return ResponseEntity.ok("Application deleted successfully.");
        } else {
            return ResponseEntity.status(404).body("Application not found.");
        }
    }


}
