package com.DACN1.EngMaster.Models;

import org.bson.types.ObjectId;

public record LessonVideo(ObjectId fileId, String contentType, long length, String cloudinaryPublicId,
                          Long cloudinaryVersion) {
    public boolean isCloudinary() {
        return cloudinaryPublicId != null;
    }
}
