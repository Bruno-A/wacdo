package net.exitvert.wacdo.configurations;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.core.annotation.Order;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.web.SecurityFilterChain;

/**
 * The H2 console is a development tool, and Spring Security blocks it by
 * default: the console is rendered in an iframe, which the default
 * {@code X-Frame-Options: DENY} forbids, and it posts forms, which the CSRF
 * protection rejects.
 * <p>
 * <p>
 * This chain opens the console in development only. It is declared before the
 * main chain and matches the console alone, so every other request keeps being
 * protected by {@link SecurityConfiguration}. The console does not exist in
 * production, where {@code spring.h2.console.enabled} is false.
 */
@Configuration
@Profile("dev")
public class DevH2ConsoleSecurityConfiguration {

    /**
     * The chain opening the console, in development only.
     *
     * @param http the builder of the chain
     * @return the chain opening the console
     * @throws Exception when the chain cannot be built
     */
    @Bean
    @Order(1)
    public SecurityFilterChain h2ConsoleSecurityFilterChain(HttpSecurity http) throws Exception {
        http
                .securityMatcher("/h2-console/**")
                .authorizeHttpRequests(authorize -> authorize.anyRequest().permitAll())
                .csrf(csrf -> csrf.ignoringRequestMatchers("/h2-console/**"))
                .headers(headers -> headers.frameOptions(frame -> frame.sameOrigin()));

        return http.build();
    }
}
