package MicReservas;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class MicReservasApplication {
    public static void main(String[] args) {

        SpringApplication.run(MicReservasApplication.class, args);
    }
}
