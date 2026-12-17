package com.gec.commons.templates;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;

import com.gec.assist.SampleInstanceLogCounter;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

public class InstanceLogCounterTest {

    @Test
    @DisplayName("test InstanceLogCounter")
    public void test_InstanceLogCounter() {

        assertDoesNotThrow(() -> {

            SampleInstanceLogCounter test = new SampleInstanceLogCounter();
            test.doSomethingTrace();
            test.doSomethingDebug();
            test.doSomethingWarn();
            test.doSomethingInfo();
            test.doSomethingError();

            test = new SampleInstanceLogCounter();
            test.doSomethingTrace();
            test.doSomethingDebug();
            test.doSomethingWarn();
            test.doSomethingInfo();
            test.doSomethingError();
        });
    }
}
