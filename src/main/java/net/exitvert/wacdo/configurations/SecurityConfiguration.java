package net.exitvert.wacdo.configurations;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;

import net.exitvert.wacdo.models.Role;
import org.springframework.security.access.hierarchicalroles.RoleHierarchy;
import org.springframework.security.access.hierarchicalroles.RoleHierarchyImpl;

/**
 * The security of the application: who may reach which screen, and where a user
 * lands once they are authenticated.
 */
@Configuration
@EnableWebSecurity
public class SecurityConfiguration {

    /**
     * The encoder of the passwords.
     *
     * @return the encoder of the passwords
     */
    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    /**
     * The filter chain protecting the application.
     *
     * @param http           the builder of the chain
     * @param successHandler the handler choosing the landing page of each role
     * @return the chain protecting the application
     * @throws Exception when the chain cannot be built
     */
    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http,
                                                   RoleBasedAuthenticationSuccessHandler successHandler) throws Exception {
        http
                .authorizeHttpRequests(authorize -> authorize
                        .requestMatchers("/login", "/error").permitAll()
                        // The browser asks for the icon of the site on every page, the login
                        // screen included: without this rule the anonymous visitor would be sent
                        // to the login page instead of being served the image. The logo of the
                        // banner is asked for on the login screen too.
                        .requestMatchers("/favicon.ico", "/favicon.svg", "/logo.svg").permitAll()
                        // The health check is the probe of the container and of the reverse proxy:
                        // it has to answer without any credential.
                        .requestMatchers("/actuator/health", "/actuator/health/**").permitAll()
                        // The information endpoint describes the running application: it is
                        // reserved to the administrators.
                        .requestMatchers("/actuator/info").hasRole(Role.ADMIN.name())
                        // The loggers endpoint changes the level of the loggers at runtime. It is
                        // reserved to the administrators too: the access of the endpoint is
                        // unrestricted by default, so the rule of this chain is what closes it.
                        .requestMatchers("/actuator/loggers", "/actuator/loggers/**").hasRole(Role.ADMIN.name())
                        // The caches endpoint shows what the application holds in memory: the names
                        // of the caches and their entries. It is reserved to the administrators.
                        .requestMatchers("/actuator/caches", "/actuator/caches/**").hasRole(Role.ADMIN.name())
                        .requestMatchers("/", "/restaurants/**", "/employees/**", "/job-positions/**").hasRole(Role.ADMIN.name())
                        // The assignments of the whole network belong to the managers, and the
                        // assignments of the collaborator himself to everybody: the hierarchy of
                        // the roles carries the administrator and the manager to both screens.
                        .requestMatchers("/affectations/**").hasRole(Role.MANAGER.name())
                        .requestMatchers("/my-assignments/**").hasRole(Role.COLLAB.name())
                        .anyRequest().authenticated())
                .formLogin(form -> form
                        .loginPage("/login")
                        .loginProcessingUrl("/login")
                        .usernameParameter("email")
                        .passwordParameter("password")
                        .successHandler(successHandler)
                        .permitAll())
                .logout(logout -> logout
                        .logoutUrl("/logout")
                        .logoutSuccessUrl("/login?logout")
                        .invalidateHttpSession(true)
                        .permitAll());

        return http.build();
    }

    /**
     * The hierarchy of the roles: an administrator is also a manager, and a manager
     * is also a collaborator.
     *
     * @return the hierarchy of the roles of the application
     */
    @Bean
    public RoleHierarchy roleHierarchy() {
        return RoleHierarchyImpl.withDefaultRolePrefix()
                .role("ADMIN").implies("MANAGER")
                .role("MANAGER").implies("COLLAB")
                .build();
    }
}
