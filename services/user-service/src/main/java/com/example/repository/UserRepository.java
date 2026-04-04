package com.example.repository;

import com.example.model.User;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface UserRepository extends JpaRepository<User, Long> {
    Optional<User> findFirstByEmailIgnoreCaseOrderByIdDesc(String email);

    List<User> findAllByEmailIgnoreCaseOrderByIdDesc(String email);
}
