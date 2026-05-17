package com.DACN1.EngMaster.Repository;

import com.DACN1.EngMaster.Models.BecomeLecRequest;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface RequestRepository extends JpaRepository<BecomeLecRequest,Long> {
}
