package com.DACS4.EngMaster.Services;

import com.DACS4.EngMaster.Models.Grammar;

public interface GrammarService {
    Boolean SaveGrammar(Grammar grammar);
    Boolean UpdateGrammar(Grammar updatedgrammar, Long NeedToUpdatedGrammar);

    Boolean DelGrammar(Long grammarid);
}
