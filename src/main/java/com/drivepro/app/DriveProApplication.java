package com.drivepro.app;

import java.util.TimeZone;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
public class DriveProApplication {

    public static void main(String[] args) {
        System.setProperty("user.timezone", "America/Lima");
        TimeZone.setDefault(TimeZone.getTimeZone("America/Lima"));
        java.time.ZoneId.systemDefault(); // refresh cached system default zone
        SpringApplication.run(DriveProApplication.class, args);
    }
}
