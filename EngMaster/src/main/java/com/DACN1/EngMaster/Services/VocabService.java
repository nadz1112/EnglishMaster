package com.DACS4.EngMaster.Services;

import com.DACS4.EngMaster.Models.Vocab;

public interface VocabService {
    Boolean SaveVocab(Vocab vocab );
    Boolean UpdateVocab(Vocab updatedvocab,Long needToUpdateVocabId);
    Boolean DelVocab(Long vocabID);

}
