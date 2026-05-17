package com.DACN1.EngMaster.Services;

import com.DACN1.EngMaster.Models.Progress;

public interface ProgressService {
    Boolean AddProgress(Long courseId, Long userId);

    Progress getProgress(Long userId, Long courseId);
}
