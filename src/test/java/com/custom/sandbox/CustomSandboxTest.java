package com.custom.sandbox;

import com.intuit.karate.junit5.Karate;

public class CustomSandboxTest {

    @Karate.Test
    Karate testUniversalEndpoint() {
        return Karate.run("classpath:features/custom/universal.feature");
    }
}
