package senadev.usermanagement.repository;

import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import senadev.usermanagement.entity.User;

public interface UserRepository extends JpaRepository<User, UUID> {
    @EntityGraph(attributePaths = { "role" })
    @Query("SELECT u FROM User u WHERE u.userName = :userName")
    Optional<User> findByUserNameWithRole(String userName);

    Optional<User> findByUserName(String userName);

    boolean existsByUserName(String userName);

    boolean existsByEmailIgnoreCase(String email);
}
