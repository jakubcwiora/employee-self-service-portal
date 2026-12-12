package pl.zpo.dashboard;

import org.springframework.boot.SpringApplication;

public class TestEmployeedashboardApplication {

	public static void main(String[] args) {
		SpringApplication.from(EmployeedashboardApplication::main).with(TestcontainersConfiguration.class).run(args);
	}

}
