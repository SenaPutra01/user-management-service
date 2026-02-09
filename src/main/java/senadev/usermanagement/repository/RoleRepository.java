package senadev.usermanagement.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import senadev.usermanagement.entity.Role;

public interface RoleRepository extends JpaRepository<Role, Long> {

}
