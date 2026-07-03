package tz.co.kobatrust.reconciliation;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.client.discovery.EnableDiscoveryClient;

@SpringBootApplication
@EnableDiscoveryClient
public final class ReconciliationServiceApplication {

    /**
     * Private constructor for utility class.
     */
    private ReconciliationServiceApplication() {
        throw new AssertionError("Utility class should not be instantiated");
    }

    /**
     * Runs the Reconciliation Service application.
     *
     * @param args command line arguments
     */
    public static void main(final String[] args) {
        SpringApplication.run(ReconciliationServiceApplication.class, args);
    }
}
