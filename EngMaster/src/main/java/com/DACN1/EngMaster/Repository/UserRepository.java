package com.DACN1.EngMaster.Repository;

import com.DACN1.EngMaster.Models.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface UserRepository  extends JpaRepository<User,Long> {
    //Optional<User> findByUserNameAndPassWord(String userName, String passWord);
    User findByUserName(String userName);
}
