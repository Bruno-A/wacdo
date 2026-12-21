package net.exitvert.wacdo;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * The entry point of the application.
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
