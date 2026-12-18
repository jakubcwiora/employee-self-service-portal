package pl.zpo.dashboard.workflow;

import pl.zpo.dashboard.org.User;
import pl.zpo.dashboard.templates.RequestTemplate;
import pl.zpo.dashboard.templates.RequestTemplatePathType;
import pl.zpo.dashboard.workflow.approver.StepTarget;

import java.util.List;

public interface ApprovalPathStrategy {

  RequestTemplatePathType supportedType();

  List<StepTarget> buildSteps(RequestTemplate template, User requester);
}
