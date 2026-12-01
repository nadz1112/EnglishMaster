package com.DA.EngMaster.Services;

import com.DA.EngMaster.Models.Vocab;

public interface VocabService {
    Boolean SaveVocab(Vocab vocab );
    Boolean UpdateVocab(Vocab updatedvocab,Long needToUpdateVocabId);
    Boolean DelVocab(Long vocabID);

}
