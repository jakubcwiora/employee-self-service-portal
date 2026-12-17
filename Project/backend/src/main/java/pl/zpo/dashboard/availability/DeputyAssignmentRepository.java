package pl.zpo.dashboard.availability;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface DeputyAssignmentRepository extends JpaRepository<DeputyAssignment, Long> {

  @EntityGraph(attributePaths = "deputy")
  List<DeputyAssignment> findAllByPrincipal_IdOrderByPriorityAsc(Long principalId);

  @EntityGraph(attributePaths = "principal")
  List<DeputyAssignment> findAllByDeputy_Id(Long deputyId);
}
