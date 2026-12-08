
package com.fitcart.backend;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.web.server.servlet.context.ServletComponentScan;

@SpringBootApplication
@ServletComponentScan
public class FitcartBackendApplication {

    public static void main(String[] args) {
        SpringApplication.run(
                FitcartBackendApplication.class, args);
    }
}
