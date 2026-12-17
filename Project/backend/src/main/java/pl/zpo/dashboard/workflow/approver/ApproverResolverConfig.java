package pl.zpo.dashboard.workflow.approver;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class ApproverResolverConfig {
  @Bean
  public ApproverResolver approverResolver(
      OrgDirectory orgDirectory,
      AvailabilityCalendar availabilityCalendar) {
    return new ApproverResolver(orgDirectory, availabilityCalendar);
  }
}
