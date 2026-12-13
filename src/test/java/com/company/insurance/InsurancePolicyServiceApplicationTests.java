package com.company.insurance;

import com.company.insurance.config.TestcontainersConfiguration;

import org.junit.jupiter.api.Test;

import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;

@SpringBootTest
@Import(TestcontainersConfiguration.class)
class InsurancePolicyServiceApplicationTests {

    @Test
    void contextLoads() {
    }
}
