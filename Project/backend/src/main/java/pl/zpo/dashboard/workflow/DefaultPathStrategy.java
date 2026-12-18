package pl.zpo.dashboard.workflow;

import org.springframework.stereotype.Component;
import pl.zpo.dashboard.org.Role;
import pl.zpo.dashboard.org.User;
import pl.zpo.dashboard.templates.RequestTemplate;
import pl.zpo.dashboard.templates.RequestTemplatePathType;
import pl.zpo.dashboard.workflow.approver.StepTarget;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

@Component
public class DefaultPathStrategy implements ApprovalPathStrategy {
  @Override
  public RequestTemplatePathType supportedType() {
    return RequestTemplatePathType.DEFAULT;
  }

  @Override
  public List<StepTarget> buildSteps(RequestTemplate template, User requester) {
    if (template.getPathType() != supportedType())
      throw new IllegalArgumentException("Szablon nie pasuje do strategii.");
    Objects.requireNonNull(template, "Szablon wniosku jest wymagany");
    Objects.requireNonNull(requester, "Wnioskodawca jest wymagany.");

    List<StepTarget> steps = new ArrayList<>();
    User supervisor = requester.getSupervisor();
    if (supervisor != null) {
      long supervisorId = Objects.requireNonNull(supervisor.getId(), "Przełożony musi " +
          "być zapisany w bazie.");
      steps.add(new StepTarget.Person(supervisorId));
    }
    steps.add(new StepTarget.RoleQueue(Role.HR));
    return List.copyOf(steps);
  }

}
