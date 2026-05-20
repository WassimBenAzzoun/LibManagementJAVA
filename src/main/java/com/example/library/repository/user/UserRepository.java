package com.example.library.repository.user;

import com.example.library.model.user.*;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface UserRepository extends JpaRepository<User, Long> {

    @EntityGraph(attributePaths = "roles")
    Optional<User> findByEmail(String email);

    boolean existsByEmail(String email);

    @EntityGraph(attributePaths = "roles")
    List<User> findAllByOrderByFullNameAsc();

    @EntityGraph(attributePaths = "roles")
    @Query("select m from MemberUser m order by m.fullName asc")
    List<MemberUser> findAllMembersOrderByFullNameAsc();
}
