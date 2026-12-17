package com.gec.commons.templates;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;

import com.gec.assist.SampleStaticLogCounter;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

public class StaticLogCounterTest {

    @Test
    @DisplayName("test StaticLogCounter")
    public void test_StaticLogCounter() {

        assertDoesNotThrow(() -> {

            SampleStaticLogCounter test = new SampleStaticLogCounter();
            test.doSomethingTrace();
            test.doSomethingDebug();
            test.doSomethingWarn();
            test.doSomethingInfo();
            test.doSomethingError();

            test = new SampleStaticLogCounter();
            test.doSomethingTrace();
            test.doSomethingDebug();
            test.doSomethingWarn();
            test.doSomethingInfo();
            test.doSomethingError();
        });
    }
}
