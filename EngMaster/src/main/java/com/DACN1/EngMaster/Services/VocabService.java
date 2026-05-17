package com.DACN1.EngMaster.Services;

import com.DACN1.EngMaster.Models.Vocab;

public interface VocabService {
    Boolean SaveVocab(Vocab vocab );
    Boolean UpdateVocab(Vocab updatedvocab,Long needToUpdateVocabId);
    Boolean DelVocab(Long vocabID);

}
