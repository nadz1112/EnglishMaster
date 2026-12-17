package com.DA.EngMaster.Controller;

import com.DA.EngMaster.Models.Grammar;
import com.DA.EngMaster.Models.Session;
import com.DA.EngMaster.Models.Vocab;
import com.DA.EngMaster.Services.CourseOwnershipGuard;
import com.DA.EngMaster.Services.GrammarServiceImp;
import com.DA.EngMaster.Services.VocabServiceImp;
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
    private final CourseOwnershipGuard ownership;

    @Autowired
    public EditSessionDetailsUiController(VocabServiceImp vocabServiceImp, GrammarServiceImp grammarServiceImp,
                                          CourseOwnershipGuard ownership) {
        this.vocabServiceImp = vocabServiceImp;
        this.grammarServiceImp = grammarServiceImp;
        this.ownership = ownership;
    }

    @RequestMapping(value = "/Editvocab", method = RequestMethod.PUT)
    @ResponseBody
    public Map<String, String> EditVocab(@RequestBody(required = false) Vocab Updatedvocab, HttpSession httpsession) {
        ownership.requireOwnedVocab(Updatedvocab == null ? null : Updatedvocab.getId(), httpsession);
        Session session = (Session) httpsession.getAttribute("Session");
        Map<String, String> response = new HashMap<>();

        if (vocabServiceImp.UpdateVocab(Updatedvocab, Updatedvocab.getId())) {
            response.put("Response", "True");
            response.put("Vocab_id", Updatedvocab.getId().toString());
            response.put("Vocabulary", Updatedvocab.getVocabulary());
            response.put("Vocab_meaning", Updatedvocab.getMeaning());
            response.put("Vocab_phonetic", Updatedvocab.getPhonetic());
            if (session != null && session.getId() != null) {
                response.put("Vocab_session_id", session.getId().toString());
            }
        }

        return response;
    }

    @RequestMapping(value = "/Editgrammar", method = RequestMethod.PUT)
    @ResponseBody
    public Map<String, String> EditGrammar(@RequestBody(required = false) Grammar Updatedgrammar, HttpSession httpsession) {
        ownership.requireOwnedGrammar(Updatedgrammar == null ? null : Updatedgrammar.getId(), httpsession);
        Session session = (Session) httpsession.getAttribute("Session");
        Map<String, String> response = new HashMap<>();

        if (grammarServiceImp.UpdateGrammar(Updatedgrammar, Updatedgrammar.getId())) {
            response.put("Response", "True");
            response.put("Grammar_id", Updatedgrammar.getId().toString());

            response.put("Grammar", Updatedgrammar.getGrammarname());
            response.put("Grammar_example", Updatedgrammar.getExample());
            response.put("Grammar_formula", Updatedgrammar.getFormula());
            response.put("Grammar_usage", Updatedgrammar.getUsage());

            if (session != null && session.getId() != null) {
                response.put("Grammar_session_id", session.getId().toString());
            }
        }


        return response;
    }

    @RequestMapping(value = "/Delvocab/{vocabid}", method = RequestMethod.DELETE)
    @ResponseBody
    public Map<String, String> DelVocab(@PathVariable Long vocabid, HttpSession httpsession) {
        ownership.requireOwnedVocab(vocabid, httpsession);
        Map<String, String> response = new HashMap<>();
        if(vocabServiceImp.DelVocab(vocabid))
        {
            response.put("Response","True");
        }
        return response;
    }

    @RequestMapping(value = "/Delgrammar/{grammarid}", method = RequestMethod.DELETE)
    @ResponseBody
    public Map<String, String> DelGrammar(@PathVariable Long grammarid, HttpSession httpsession) {
        ownership.requireOwnedGrammar(grammarid, httpsession);
        Map<String, String> response = new HashMap<>();
        if(grammarServiceImp.DelGrammar(grammarid))
        {
            response.put("Response","True");
        }
        return response;
    }
}
