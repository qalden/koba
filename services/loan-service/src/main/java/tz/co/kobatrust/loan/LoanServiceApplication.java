package tz.co.kobatrust.loan;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.client.discovery.EnableDiscoveryClient;

@SpringBootApplication
@EnableDiscoveryClient
public final class LoanServiceApplication {

    /**
     * Private constructor for utility class.
     */
    private LoanServiceApplication() {
        throw new AssertionError("Utility class should not be instantiated");
    }

    /**
     * Runs the Loan Service application.
     *
     * @param args command line arguments
     */
    public static void main(final String[] args) {
        SpringApplication.run(LoanServiceApplication.class, args);
    }
}

