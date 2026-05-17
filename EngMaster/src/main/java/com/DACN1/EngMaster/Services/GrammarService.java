package com.DACN1.EngMaster.Services;

import com.DACN1.EngMaster.Models.Grammar;

public interface GrammarService {
    Boolean SaveGrammar(Grammar grammar);
    Boolean UpdateGrammar(Grammar updatedgrammar, Long NeedToUpdatedGrammar);

    Boolean DelGrammar(Long grammarid);
}
