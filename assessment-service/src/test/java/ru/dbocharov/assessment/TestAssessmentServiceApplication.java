package ru.dbocharov.assessment;

import org.springframework.boot.SpringApplication;

public class TestAssessmentServiceApplication {

    public static void main(String[] args) {
        SpringApplication.from(AssessmentServiceApplication::main).with(TestcontainersConfiguration.class).run(args);
    }

}
