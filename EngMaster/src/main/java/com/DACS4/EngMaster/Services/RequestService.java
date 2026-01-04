package com.DACS4.EngMaster.Services;

import com.DACS4.EngMaster.Models.BecomeLecRequest;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

public interface RequestService {
    Boolean saveRequest(String fullName, String email, String phone, String degree, int experience, MultipartFile cv, String coverLetter,Long userId);

    List<BecomeLecRequest> getRequest();

    Boolean acceptApplication(Long applicationId,Long userId);
    Boolean deleteApplication(Long applicationId);
}
