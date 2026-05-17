package com.DACN1.EngMaster.Repository;

import com.DACN1.EngMaster.Models.Grammar;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface GrammarRepository extends JpaRepository<Grammar,Long> {
}
