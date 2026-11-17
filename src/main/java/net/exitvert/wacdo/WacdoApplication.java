package net.exitvert.wacdo;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * The entry point of the application.
 *
 * <p>It carries no rule: it only starts Spring Boot, which scans the packages of the
 * application and wires the three layers together.
 */
@SpringBootApplication
public class WacdoApplication {

    /**
     * Starts the application.
     *
     * @param args the arguments of the command line
     */
    public static void main(String[] args) {
        SpringApplication.run(WacdoApplication.class, args);
    }

}
