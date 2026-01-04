package com.DACS4.EngMaster.Repository;


import com.DACS4.EngMaster.Models.Session;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository

public interface SessionRepository extends JpaRepository<Session,Long> {
}
