package com.DACS4.EngMaster.Controller;

import com.DACS4.EngMaster.Models.*;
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
public class AddSessionDetailsUiController {
    private final VocabServiceImp vocabServiceImp;
    private final GrammarServiceImp grammarServiceImp;
    private   Map<String, String> response = new HashMap<>();

    @Autowired
    public AddSessionDetailsUiController(VocabServiceImp vocabServiceImp, GrammarServiceImp grammarServiceImp) {
        this.vocabServiceImp = vocabServiceImp;
        this.grammarServiceImp = grammarServiceImp;
    }

    @RequestMapping(value = "/Addvocab", method = RequestMethod.POST)
    @ResponseBody
    public Map<String, String> SaveVocab(@RequestBody Vocab vocab, HttpSession httpsession) {
        Session session = (Session) httpsession.getAttribute("Session");
        System.out.println("session from add vocab http session: "+session);

        vocab.setSession(session);

        if(vocabServiceImp.SaveVocab(vocab))
        {
            httpsession.setAttribute("Vocab",vocab);

            response.put("Response","True");
            response.put("Vocab_id",vocab.getId().toString());
            response.put("Vocabulary",vocab.getVocabulary());
            response.put("Vocab_meaning", vocab.getMeaning());
            response.put("Vocab_phonetic", vocab.getPhonetic());
            response.put("Vocab_session_id", vocab.getSession().getId().toString());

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
        Session session;
        session = (Session) httpsession.getAttribute("Session");
        System.out.println("session from add grammar http session: "+session);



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
            response.put("Grammar_session_id", grammar.getSession().getId().toString());

        }
        else
        {
            response.put("Response","Error");
        }

        return response;
    }

}