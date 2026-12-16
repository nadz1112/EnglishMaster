package com.DA.EngMaster.Controller;

import com.DA.EngMaster.Models.Grammar;
import com.DA.EngMaster.Models.Session;
import com.DA.EngMaster.Models.Vocab;
import com.DA.EngMaster.Services.CourseOwnershipGuard;
import com.DA.EngMaster.Services.GrammarServiceImp;
import com.DA.EngMaster.Services.VocabServiceImp;
import jakarta.servlet.http.HttpSession;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.HashMap;
import java.util.Map;

@Controller
public class AddSessionDetailsUiController {
    private final VocabServiceImp vocabServiceImp;
    private final GrammarServiceImp grammarServiceImp;
    private final CourseOwnershipGuard ownership;

    @Autowired
    public AddSessionDetailsUiController(VocabServiceImp vocabServiceImp, GrammarServiceImp grammarServiceImp,
                                         CourseOwnershipGuard ownership) {
        this.vocabServiceImp = vocabServiceImp;
        this.grammarServiceImp = grammarServiceImp;
        this.ownership = ownership;
    }

    @RequestMapping(value = "/Addvocab", method = RequestMethod.POST)
    @ResponseBody
    public Map<String, String> SaveVocab(@RequestBody Vocab vocab, HttpSession httpsession) {
        ownership.requireLecturer(httpsession);
        Session rawSession = (Session) httpsession.getAttribute("Session");
        if (rawSession == null || rawSession.getId() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Chưa chọn chương học.");
        }
        Session session = ownership.requireOwnedSession(rawSession.getId(), httpsession);

        Map<String, String> response = new HashMap<>();
        vocab.setSession(session);

        if(vocabServiceImp.SaveVocab(vocab))
        {
            httpsession.setAttribute("Vocab",vocab);

            response.put("Response","True");
            response.put("Vocab_id",vocab.getId().toString());
            response.put("Vocabulary",vocab.getVocabulary());
            response.put("Vocab_meaning", vocab.getMeaning());
            response.put("Vocab_phonetic", vocab.getPhonetic());
            response.put("Vocab_session_id", session.getId().toString());

        }
        else
        {
            response.put("Response","Error");
        }

        return response;
    }


    @RequestMapping(value = "/Addgrammar", method = RequestMethod.POST)
    @ResponseBody
    public Map<String, String> SaveGrammar(@RequestBody Grammar grammar, HttpSession httpsession) {
        ownership.requireLecturer(httpsession);
        Session rawSession = (Session) httpsession.getAttribute("Session");
        if (rawSession == null || rawSession.getId() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Chưa chọn chương học.");
        }
        Session session = ownership.requireOwnedSession(rawSession.getId(), httpsession);

        Map<String, String> response = new HashMap<>();
        grammar.setSession(session);

        if(grammarServiceImp.SaveGrammar(grammar) )
        {
            httpsession.setAttribute("Grammar",grammar);

            response.put("Response","True");

            response.put("Grammar_id",grammar.getId().toString());

            response.put("Grammar",grammar.getGrammarname());
            response.put("Grammar_example", grammar.getExample());
            response.put("Grammar_formula", grammar.getFormula());
            response.put("Grammar_usage", grammar.getUsage());
            response.put("Grammar_session_id", session.getId().toString());

        }
        else
        {
            response.put("Response","Error");
        }

        return response;
    }

}