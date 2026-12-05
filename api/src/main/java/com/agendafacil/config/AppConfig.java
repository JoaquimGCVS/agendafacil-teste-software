package com.agendafacil.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import java.time.Clock;
import java.time.ZoneId;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class AppConfig {

    @Bean
    Clock clock(@Value("${app.timezone}") String timezone) {
        return Clock.system(ZoneId.of(timezone));
    }

    @Bean
    OpenAPI openApi() {
        return new OpenAPI().info(new Info()
                .title("AgendaFácil API")
                .version("1.0.0")
                .description("Agendamento de serviços (agenda única, 08:00 às 18:00)."));
    }
}
