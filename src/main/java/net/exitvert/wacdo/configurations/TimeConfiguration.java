package net.exitvert.wacdo.configurations;

import java.time.Clock;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * The clock of the application.
 */
@Configuration
public class TimeConfiguration {

    /**
     * The clock the services read the current day from.
     *
     * @return the clock of the application
     */
    @Bean
    public Clock clock() {
        return Clock.systemDefaultZone();
    }

}
