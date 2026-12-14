package com.gec.commons.templates;

import com.gec.assist.SampleInstanceLogCounter;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;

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
