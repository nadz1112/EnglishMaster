package com.DACN1.EngMaster.Services;

import com.DACN1.EngMaster.Models.BecomeLecRequest;

import com.DACN1.EngMaster.Models.User;
import com.DACN1.EngMaster.Repository.MongoCascadeDelete;
import com.DACN1.EngMaster.Repository.RequestRepository;
import com.DACN1.EngMaster.Repository.UserRepository;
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
    @Autowired
    private MongoCascadeDelete cascadeDelete;
    @Override
    public Boolean saveRequest(BecomeLecRequest request, MultipartFile cv, Long userId) {
        Optional<User> user = userRepository.findById(userId);
        if (user.isEmpty()) return false;
        request.setUser(user.get());
        try {
            request.setCvFile(cv.getBytes());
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
                if(user.isPresent()) {
                    User userFound = user.get();
                    cascadeDelete.lecturerRequest(applicationId);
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
            cascadeDelete.lecturerRequest(applicationId);
            return true;
        }


        return false;
    }
}
