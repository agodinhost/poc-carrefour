package com.gec.commons.templates;

import com.gec.assist.SampleStaticLogCounter;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;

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
