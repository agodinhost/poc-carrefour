package com.gec;

import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mockStatic;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;
import org.springframework.boot.SpringApplication;

@DisplayName("MainApplication tests")
class MainApplicationTest {

    @Test
    void mainDeveIniciarAplicacaoSpring() {
        String[] args = {"--spring.profiles.active=test"};

        try (MockedStatic<SpringApplication> spring = mockStatic(SpringApplication.class)) {
            MainApplication.main(args);

            spring.verify(() -> SpringApplication.run(eq(MainApplication.class), eq(args)));
        }
    }
}
