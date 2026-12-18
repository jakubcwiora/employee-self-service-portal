package pl.zpo.dashboard.templates;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface RequestTemplateRepository  extends JpaRepository<RequestTemplate, Long> {

  List<RequestTemplate> findAllByActiveTrueOrderByNameAsc();
}
