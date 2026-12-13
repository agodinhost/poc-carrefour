package com.gec.commons.exceptions;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

public class ForecourtMessageExceptionTest {

  @Test
  @DisplayName("test simple message")
  public void test_simple_message() {

    final ForecourtMessageException e = new ForecourtMessageException("simple message");
    assertEquals("simple message", e.getMessage(), "should be 'simple message'");
  }

  @Test
  @DisplayName("test formated message")
  public void test_formated_message() {

    final ForecourtMessageException e = new ForecourtMessageException("formated message, par1={}, par2={}, par3={}", 1, "2", (short) 3);
    assertEquals("formated message, par1=1, par2=2, par3=3", e.getMessage(), "message does not match");
  }

  @Test
  @DisplayName("test formated message with throwable")
  public void test_formated_message_with_throwable() {

    final IllegalArgumentException iae = new IllegalArgumentException("dunno");

    final ForecourtMessageException e = new ForecourtMessageException("formated message, par1={}, par2={}, par3={}", 1, "2", (short) 3, iae);
    assertEquals("formated message, par1=1, par2=2, par3=3", e.getMessage(), "message does not match");
  }

  @Test
  @DisplayName("test simple message with throwable")
  public void test_simple_message_with_throwable() {

    final IllegalArgumentException iae = new IllegalArgumentException("dunno");

    final ForecourtMessageException e = new ForecourtMessageException("simple message", iae);
    assertEquals("simple message", e.getMessage(), "message does not match");
  }

  @Test
  @DisplayName("test no message with throwable")
  public void test_no_message_with_throwable() {

    final IllegalArgumentException iae = new IllegalArgumentException("dunno");

    final ForecourtMessageException e = new ForecourtMessageException(iae);
    assertEquals("dunno", e.getMessage(), "message does not match");
  }
}
