package com.gamerevents;

import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;
import org.springframework.boot.SpringApplication;

import static org.mockito.Mockito.mockStatic;

class GamerEventsApplicationMainTest {

    @Test
    void mainDelegatesToSpringApplication() {
        String[] args = {"--test"};
        try (MockedStatic<SpringApplication> mocked = mockStatic(SpringApplication.class)) {
            GamerEventsApplication.main(args);
            mocked.verify(() -> SpringApplication.run(GamerEventsApplication.class, args));
        }
    }
}
