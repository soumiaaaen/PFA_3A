package ma.ensias.pedagogicalmonitoring;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

@SpringBootApplication
@ConfigurationPropertiesScan
public class PedagogicalMonitoringServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(PedagogicalMonitoringServiceApplication.class, args);
    }
}
