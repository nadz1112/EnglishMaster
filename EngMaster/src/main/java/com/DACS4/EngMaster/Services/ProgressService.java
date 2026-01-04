package com.DACS4.EngMaster.Services;

import com.DACS4.EngMaster.Models.Progress;

public interface ProgressService {
    Boolean AddProgress(Long courseId, Long userId);

    Progress getProgress(Long userId, Long courseId);
}
