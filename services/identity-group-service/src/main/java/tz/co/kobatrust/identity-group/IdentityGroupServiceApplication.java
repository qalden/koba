package tz.co.kobatrust.identity_group;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.client.discovery.EnableDiscoveryClient;

@SpringBootApplication
@EnableDiscoveryClient
public class IdentityGroupServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(IdentityGroupServiceApplication.class, args);
    }
}
