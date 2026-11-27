package net.exitvert.wacdo.configurations;

import java.time.Clock;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * The clock of the application.
 *
 * <p>The state of an assignment depends on the day it is read on: an assignment that starts in
 * three months is not running today, and one that ended yesterday is over. The current day is
 * therefore a dependency of the services, and it comes from this clock rather than from a direct
 * call to the system clock: the tests pin it, and the application reads the same day everywhere.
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
