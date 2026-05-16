package com.DACS4.EngMaster.Repository;

import com.DACS4.EngMaster.Models.Vocab;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface VocabRepository extends JpaRepository<Vocab,Long>
        {
}
