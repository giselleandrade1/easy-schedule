package br.edu.ads.easyschedule;

import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Profile;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;

@SpringBootApplication
public class EasyScheduleApplication {
    public static void main(String[] args) {
        SpringApplication.run(EasyScheduleApplication.class, args);
    }

    @Bean
    @Profile("fly-release")
    @Order(Ordered.LOWEST_PRECEDENCE)
    CommandLineRunner closeAfterReleasePreflight(ConfigurableApplicationContext context) {
        return args -> context.close();
    }
}
