package pl.zpo.dashboard.workflow;

import org.springframework.stereotype.Component;
import pl.zpo.dashboard.org.Role;
import pl.zpo.dashboard.org.User;
import pl.zpo.dashboard.templates.RequestTemplate;
import pl.zpo.dashboard.templates.RequestTemplatePathType;
import pl.zpo.dashboard.workflow.approver.StepTarget;

import java.util.List;
import java.util.Objects;

@Component
public class FixedPathStrategy implements ApprovalPathStrategy {
  @Override
  public RequestTemplatePathType supportedType() {
    return RequestTemplatePathType.FIXED;
  }

  @Override
  public List<StepTarget> buildSteps(RequestTemplate template, User requester) {
    if (template.getPathType() != supportedType())
      throw new IllegalArgumentException("Szablon nie pasuje do strategii.");
    Objects.requireNonNull(template, "Szablon wniosku jest wymagany");
    Objects.requireNonNull(requester, "Wnioskodawca jest wymagany.");

    List<Role> targetRoles = template.getFixedRoles();
    if (targetRoles.isEmpty()) {
      throw new IllegalArgumentException("Lista ról jest wymagana, przy wnioskach FIXED");
    }
    return targetRoles.stream().<StepTarget>map(StepTarget.RoleQueue::new).toList();
  }
}
