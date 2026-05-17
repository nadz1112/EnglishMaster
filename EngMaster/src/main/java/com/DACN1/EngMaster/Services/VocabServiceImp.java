package com.DACN1.EngMaster.Services;

import com.DACN1.EngMaster.Models.Vocab;
import com.DACN1.EngMaster.Repository.VocabRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.Optional;

@Service
public class VocabServiceImp implements VocabService{
    private final VocabRepository repo;

    @Autowired
    public VocabServiceImp(VocabRepository repo) {
        this.repo = repo;
    }

    @Override
    public Boolean SaveVocab(Vocab vocab) {

        try {
            repo.save(vocab);
            System.out.println("Saved vocabulary: "+vocab);
            return true;
        }
        catch (Exception e)
        {
            System.out.println("Error Saving vocabulary");
            e.printStackTrace();
            return false;
        }
    }
@Override
    public Boolean UpdateVocab(Vocab updatedvocab,Long needToUpdateVocabId)
    {
        try {
            Optional<Vocab> NeedToUpdateVocab = repo.findById(needToUpdateVocabId);
            if (NeedToUpdateVocab.isPresent()) {

                Vocab needToUpdateVocab = NeedToUpdateVocab.get();

                System.out.println("Need To Update Vocab: " + needToUpdateVocab);

                System.out.println("Updated Vocab: " + updatedvocab);

                needToUpdateVocab.setVocabulary(updatedvocab.getVocabulary());
                needToUpdateVocab.setMeaning(updatedvocab.getMeaning());
                needToUpdateVocab.setPhonetic(updatedvocab.getPhonetic());

                System.out.println("Vocab after updated: " + needToUpdateVocab);
                repo.save(needToUpdateVocab);
                return true;
            }
            else
                return false;
        }
        catch (Exception e)
        {
            e.printStackTrace();
            return false;
        }
    }
    @Override
    public Boolean DelVocab(Long vocabid)
    {
        try{

            if (repo.existsById(vocabid)) {
            repo.deleteById(vocabid);
            return true;
            }
            else {
                return false; // Vocab with the given ID doesn't exist
            }
        }
        catch (Exception e)
        {
            e.printStackTrace();
            return false;
        }
    }
}

