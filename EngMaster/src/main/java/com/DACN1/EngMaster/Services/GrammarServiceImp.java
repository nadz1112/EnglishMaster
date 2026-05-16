package com.DACS4.EngMaster.Services;

import com.DACS4.EngMaster.Models.Grammar;
import com.DACS4.EngMaster.Repository.GrammarRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.Optional;

@Service

public class GrammarServiceImp implements GrammarService{
    private final GrammarRepository repo;

    @Autowired
    public GrammarServiceImp(GrammarRepository repo) {
        this.repo = repo;
    }

    @Override
    public Boolean SaveGrammar(Grammar grammar) {
        try {
            System.out.println("Saved grammar: "+grammar);
            repo.save(grammar);
            return true;
        }
        catch (Exception e)
        {
            System.out.println("Error Saving grammar");
            e.printStackTrace();
            return false;
        }
    }

    @Override
    public Boolean UpdateGrammar(Grammar updatedgrammar, Long NeedToUpdatedGrammarId) {

            try {
                Optional<Grammar> NeedToUpdateGrammar = repo.findById(NeedToUpdatedGrammarId);
                if (NeedToUpdateGrammar.isPresent()) {

                    Grammar needToUpdateGrammar = NeedToUpdateGrammar.get();

                    System.out.println("Need To Update Grammar: " + needToUpdateGrammar);

                    System.out.println("Updated grammar: " + updatedgrammar);

                    needToUpdateGrammar.setExample(updatedgrammar.getExample());
                    needToUpdateGrammar.setGrammarname(updatedgrammar.getGrammarname());
                    needToUpdateGrammar.setFormula(updatedgrammar.getFormula());
                    needToUpdateGrammar.setUsage(updatedgrammar.getUsage());

                    System.out.println("Grammar after updated: " + needToUpdateGrammar);
                    repo.save(needToUpdateGrammar);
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
    public Boolean DelGrammar(Long grammarid) {
        try{

            if (repo.existsById(grammarid)) {
                repo.deleteById(grammarid);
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
