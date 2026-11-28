package com.DACN1.EngMaster.Repository;

import com.DACN1.EngMaster.Models.User;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Repository;
import java.util.List;

@Repository
public interface UserRepository  extends MongoRepository<User,Long> {
    //Optional<User> findByUserNameAndPassWord(String userName, String passWord);
    User findByUserName(String userName);
    List<User> findAllByUserName(String userName);
}
