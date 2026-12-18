package pl.zpo.dashboard.workflow;

public class IllegalStateTransitionException extends RuntimeException {
  public IllegalStateTransitionException(RequestStatus status, RequestStatus target) {
    super((String.format("Przejście ze stanu %s do %s nie jest dozwolone.",
        status.toString(), target.toString())));
  }
}
