package pl.zpo.dashboard.workflow;


import java.util.Set;

public enum RequestStatus {
  SUBMITTED, IN_APPROVAL, APPROVED, REJECTED, WITHDRAWN;

  public Set<RequestStatus> allowedTransitions() {
    return switch (this) {
      case APPROVED, REJECTED, WITHDRAWN -> Set.of();
      case SUBMITTED -> Set.of(IN_APPROVAL, REJECTED, WITHDRAWN, APPROVED);
      case IN_APPROVAL -> Set.of(APPROVED, REJECTED, WITHDRAWN);
    };
  }

  public boolean canTransitionTo(RequestStatus target) {
    return allowedTransitions().contains(target);
  }

  public boolean isTerminal() {
    return allowedTransitions().isEmpty();
  }

  public RequestStatus transitionTo(RequestStatus target) {
    if (!canTransitionTo(target)) {
      throw new IllegalStateTransitionException(this, target);
    }
    return target;
  }
}
