package com.DA.EngMaster.Services;

import com.DA.EngMaster.Models.Progress;

public interface ProgressService {
    Boolean AddProgress(Long courseId, Long userId);

    Progress getProgress(Long userId, Long courseId);
}
