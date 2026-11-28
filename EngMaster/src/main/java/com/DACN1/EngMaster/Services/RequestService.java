package com.DACN1.EngMaster.Services;

import com.DACN1.EngMaster.Models.BecomeLecRequest;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

public interface RequestService {
    Boolean saveRequest(BecomeLecRequest request, MultipartFile cv, Long userId);

    List<BecomeLecRequest> getRequest();

    Boolean acceptApplication(Long applicationId,Long userId);
    Boolean deleteApplication(Long applicationId);
}
