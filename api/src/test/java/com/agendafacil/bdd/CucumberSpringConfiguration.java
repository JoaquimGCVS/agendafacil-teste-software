package com.agendafacil.bdd;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZoneOffset;
import io.cucumber.spring.CucumberContextConfiguration;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.SpringBootTest.WebEnvironment;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;

/**
 * Sobe a aplicação inteira em uma porta aleatória (H2 em memória) para que os steps
 * chamem a API por HTTP real, como um cliente faria.
 */
@CucumberContextConfiguration
@SpringBootTest(webEnvironment = WebEnvironment.RANDOM_PORT)
@Import(CucumberSpringConfiguration.ClockConfig.class)
public class CucumberSpringConfiguration {

    @TestConfiguration
    static class ClockConfig {
        @Bean
        @Primary
        ControllableClock controllableClock() {
            return new ControllableClock();
        }
    }

    /** Relógio que os cenários ajustam com o passo "Dado que agora é ...", tornando a RN03 determinística. */
    public static class ControllableClock extends Clock {

        private volatile Instant instant = Instant.now();

        public void setNow(LocalDateTime now) {
            this.instant = now.toInstant(ZoneOffset.UTC);
        }

        @Override
        public ZoneId getZone() {
            return ZoneOffset.UTC;
        }

        @Override
        public Clock withZone(ZoneId zone) {
            return Clock.fixed(instant, zone);
        }

        @Override
        public Instant instant() {
            return instant;
        }
    }
}
