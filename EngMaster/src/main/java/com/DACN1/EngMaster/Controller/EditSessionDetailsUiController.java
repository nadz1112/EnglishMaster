package com.DACS4.EngMaster.Controller;

import com.DACS4.EngMaster.Models.Grammar;
import com.DACS4.EngMaster.Models.Session;
import com.DACS4.EngMaster.Models.Vocab;
import com.DACS4.EngMaster.Services.GrammarServiceImp;
import com.DACS4.EngMaster.Services.VocabServiceImp;
import jakarta.servlet.http.HttpSession;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;

@Controller
public class EditSessionDetailsUiController {
    private final VocabServiceImp vocabServiceImp;
    private final GrammarServiceImp grammarServiceImp;
    private final Map<String, String> response = new HashMap<>();

    @Autowired
    public EditSessionDetailsUiController(VocabServiceImp vocabServiceImp, GrammarServiceImp grammarServiceImp) {
        this.vocabServiceImp = vocabServiceImp;
        this.grammarServiceImp = grammarServiceImp;
    }

    @RequestMapping(value = "/Editvocab", method = RequestMethod.PUT)
    @ResponseBody
    public Map<String, String> EditVocab(@RequestBody Vocab Updatedvocab, HttpSession httpsession) {
        Session session = (Session) httpsession.getAttribute("Session");
        System.out.println("session from edit vocab http session: " + session);
        System.out.println("Updated Vocab from edit vocab: " + Updatedvocab);

        if (vocabServiceImp.UpdateVocab(Updatedvocab, Updatedvocab.getId())) {
            response.put("Response", "True");
            response.put("Vocab_id", Updatedvocab.getId().toString());
            response.put("Vocabulary", Updatedvocab.getVocabulary());
            response.put("Vocab_meaning", Updatedvocab.getMeaning());
            response.put("Vocab_phonetic", Updatedvocab.getPhonetic());
            response.put("Vocab_session_id", session.getId().toString());
        }

        return response;
    }

    @RequestMapping(value = "/Editgrammar", method = RequestMethod.PUT)
    @ResponseBody
    public Map<String, String> EditGrammar(@RequestBody Grammar Updatedgrammar, HttpSession httpsession) {
        Session session = (Session) httpsession.getAttribute("Session");
        System.out.println("session from edit grammar http session: " + session);
        System.out.println("Updated grammar from edit vocab: " + Updatedgrammar);

        if (grammarServiceImp.UpdateGrammar(Updatedgrammar, Updatedgrammar.getId())) {
            response.put("Response", "True");
            response.put("Grammar_id", Updatedgrammar.getId().toString());

            response.put("Grammar", Updatedgrammar.getGrammarname());
            response.put("Grammar_example", Updatedgrammar.getExample());
            response.put("Grammar_formula", Updatedgrammar.getFormula());
            response.put("Grammar_usage", Updatedgrammar.getUsage());

            response.put("Grammar_session_id", session.getId().toString());
        }


        return response;
    }

    @RequestMapping(value = "/Delvocab/{vocabid}", method = RequestMethod.DELETE)
    @ResponseBody
    public Map<String, String> DelVocab(@PathVariable Long vocabid) {
        System.out.println("Id to delete from del quizz: " + vocabid);
            if(vocabServiceImp.DelVocab(vocabid))
            {
                response.put("Response","True");
            }
        return response;
    }

    @RequestMapping(value = "/Delgrammar/{grammarid}", method = RequestMethod.DELETE)
    @ResponseBody
    public Map<String, String> DelGrammar(@PathVariable Long grammarid) {
        System.out.println("Id to delete from del grammar: " + grammarid);
        if(grammarServiceImp.DelGrammar(grammarid))
        {
            response.put("Response","True");
        }
        return response;
    }
}
