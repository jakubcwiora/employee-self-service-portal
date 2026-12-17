package pl.zpo.dashboard.workflow.approver;

public class NoEligibleApproverException extends RuntimeException {
  public NoEligibleApproverException(String message) {
    super((message));
  }
}
