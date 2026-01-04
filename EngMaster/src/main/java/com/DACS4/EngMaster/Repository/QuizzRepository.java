package com.DACS4.EngMaster.Repository;


import com.DACS4.EngMaster.Models.Quizz;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface QuizzRepository extends JpaRepository<Quizz,Long> {
}
