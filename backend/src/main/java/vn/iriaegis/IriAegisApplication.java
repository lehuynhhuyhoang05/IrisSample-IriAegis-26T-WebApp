package vn.iriaegis;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class IriAegisApplication {
    public static void main(String[] args) {
        SpringApplication.run(IriAegisApplication.class, args);
    }
}
