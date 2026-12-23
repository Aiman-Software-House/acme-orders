package com.acme.orders;

import org.springframework.boot.SpringApplication;

public class TestAcmeOrdersApplication {

  public static void main(String[] args) {
    SpringApplication.from(AcmeOrdersApplication::main)
        .with(TestcontainersConfiguration.class)
        .run(args);
  }
}
