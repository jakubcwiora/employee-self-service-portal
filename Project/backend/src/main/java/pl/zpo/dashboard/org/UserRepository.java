package pl.zpo.dashboard.org;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Long> {

  @EntityGraph(attributePaths = {"roles", "department"})
  Optional<User> findByUsernameIgnoreCase(String username);

  boolean existsByUsernameIgnoreCase(String username);

  @Query("""
      SELECT DISTINCT u
      FROM User u
      JOIN u.roles r
      WHERE r = :role AND u.active = true
      """)
  List<User> findActiveWithRole(@Param("role") Role role);

  @Query("""
      SELECT u FROM User u
      LEFT JOIN FETCH u.supervisor
      WHERE u.id = :id
      """)
  Optional<User> findWithSupervisorById(@Param("id") Long userId);

  @EntityGraph(attributePaths = {"roles", "supervisor"})
  Optional<User> findWithRolesAndSupervisorById(Long id);

  @Query("""
      SELECT DISTINCT u
      FROM User u
      WHERE :role MEMBER OF u.roles
      """)
  @EntityGraph(attributePaths = {"roles", "supervisor"})
  List<User> findAllWithRolesByRole(@Param("role") Role role);


}
