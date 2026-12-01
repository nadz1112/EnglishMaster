package com.DA.EngMaster.Services;

import com.DA.EngMaster.Models.Grammar;

public interface GrammarService {
    Boolean SaveGrammar(Grammar grammar);
    Boolean UpdateGrammar(Grammar updatedgrammar, Long NeedToUpdatedGrammar);

    Boolean DelGrammar(Long grammarid);
}
