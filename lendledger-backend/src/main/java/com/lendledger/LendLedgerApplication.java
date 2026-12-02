package com.lendledger;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Entry point of the LendLedger backend.
 * Running this class starts an embedded Tomcat server on port 8080.
 */
@SpringBootApplication
public class LendLedgerApplication {

    public static void main(String[] args) {
        SpringApplication.run(LendLedgerApplication.class, args);
    }
}
