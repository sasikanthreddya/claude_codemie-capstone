package com.calleridentifier.e2e;

import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Scope;

import com.calleridentifier.CallerIdentifierApplication;

import io.cucumber.spring.CucumberContextConfiguration;

/**
 * Starts the real application on a random port inside the test JVM, so steps can drive it through a
 * browser and also do read-only checks against the same in-memory H2 database (architecture Q-7).
 */
@CucumberContextConfiguration
@SpringBootTest(
        classes = {CallerIdentifierApplication.class, E2eSpringConfiguration.Beans.class},
        webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
public class E2eSpringConfiguration {

    @Configuration(proxyBeanMethods = false)
    static class Beans {

        @Bean
        PlaywrightHolder playwrightHolder() {
            return new PlaywrightHolder();
        }

        @Bean
        @Scope("cucumber-glue")
        ScenarioContext scenarioContext() {
            return new ScenarioContext();
        }
    }
}
