package pl.zpo.dashboard.availability;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;

public interface AbsenceRepository extends JpaRepository<Absence, Long> {
  @Query("""
      SELECT a FROM Absence a
      WHERE a.user.id = :userId
        AND a.startDate <= :date
        AND a.endDate >= :date
      """)
  List<Absence> findActiveOnDate(@Param("userId") Long userId,
                                 @Param("date") LocalDate date);

  @Query("""
      SELECT a FROM Absence a
      WHERE a.user.id = :userId
        AND a.endDate >= :day
      """)
  List<Absence> findEndingOnOrAfter(@Param("userId") Long userId,
                                    @Param("day") LocalDate day);

  default boolean existsActiveOnDate(Long userId, LocalDate date) {
    return !findActiveOnDate(userId, date).isEmpty();
  }
}
