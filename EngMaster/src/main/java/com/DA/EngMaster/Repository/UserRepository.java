package com.DA.EngMaster.Repository;

import com.DA.EngMaster.Models.User;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.data.mongodb.repository.Query;
import org.springframework.stereotype.Repository;
import java.util.List;
import java.util.Optional;

@Repository
public interface UserRepository  extends MongoRepository<User,Long> {
    //Optional<User> findByUserNameAndPassWord(String userName, String passWord);
    User findByUserName(String userName);
    List<User> findAllByUserName(String userName);
    boolean existsByUserNameIgnoreCase(String userName);
    boolean existsByEmailIgnoreCase(String email);

    @Query(value = "{ '_id': ?0 }", fields = "{ 'locked': 1, 'accessRevision': 1 }")
    Optional<User> findSessionStateById(Long id);
}
