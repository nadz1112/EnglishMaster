package com.DACS4.EngMaster.Services;

import com.DACS4.EngMaster.Models.BecomeLecRequest;

import com.DACS4.EngMaster.Models.User;
import com.DACS4.EngMaster.Repository.RequestRepository;
import com.DACS4.EngMaster.Repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.Optional;

@Service
public class RequestServiceImp implements RequestService {

    @Autowired
    private RequestRepository requestRepository;
    @Autowired
    private UserRepository userRepository;
    @Override
    public Boolean saveRequest(String fullName, String email, String phone, String degree, int experience, MultipartFile cv, String coverLetter,Long userId) {
       Optional<User> user = userRepository.findById(userId);

        BecomeLecRequest request = new BecomeLecRequest();
        request.setFullName(fullName);
        request.setEmail(email);
        request.setPhone(phone);
        request.setDegree(degree);
        request.setExperience(experience);
        request.setCoverLetter(coverLetter);
        request.setUser(user.get());


        try {
            if (!cv.isEmpty()) {
                request.setCvFile(cv.getBytes()); // Save the CV file as byte array
            }
            requestRepository.save(request);
            return true;
        }
        catch (Exception e)
        {
            e.printStackTrace();
            return false;
        }

    }

    @Override
    public List<BecomeLecRequest> getRequest() {
        return requestRepository.findAll();
    }

    @Override
    public Boolean acceptApplication(Long applicationId,Long userId) {
        try {
            Optional<BecomeLecRequest> request = requestRepository.findById(applicationId);
            BecomeLecRequest becomeLecRequest = request.get();
            System.out.println("Userid need to update: "+becomeLecRequest.getUserId());
            if(request.isPresent())
            {
                Optional<User> user = userRepository.findById(becomeLecRequest.getUserId());
                System.out.println("User need to update: "+user);
                if(user.isPresent()) {
                    User userFound = user.get();
                    requestRepository.deleteById(applicationId);
                    userFound.setRole("lecturer");
                    userRepository.save(userFound);
                    return true;
                }

            }
            return false;
        }
        catch (Exception e)
        {
            e.printStackTrace();
            return false;
        }

    }

    @Override
    public Boolean deleteApplication(Long applicationId) {

        Optional<BecomeLecRequest> request = requestRepository.findById(applicationId);
        if(request.isPresent())
        {
            BecomeLecRequest lecRequest = request.get();
            requestRepository.deleteById(lecRequest.getId());
            return true;
        }


        return false;
    }
}
