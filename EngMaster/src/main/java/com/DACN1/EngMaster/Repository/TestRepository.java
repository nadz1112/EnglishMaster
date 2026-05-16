package com.DACS4.EngMaster.Repository;

import com.DACS4.EngMaster.Models.Test;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface TestRepository  extends JpaRepository<Test,Long> {
}
