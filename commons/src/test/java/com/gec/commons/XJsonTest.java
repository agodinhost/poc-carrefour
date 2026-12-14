package com.gec.commons;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static com.gec.commons.XJson.getObjectMapper;
import static com.gec.assist.XClass.hasOnlyStaticMembers;
import static org.junit.jupiter.api.Assertions.assertNotNull;

/**
 * <p>XJson utilities tests.</p>
 */
public class XJsonTest {

  @Test
  @DisplayName("XJson should have only static members")
  public void XJson_shouldHaveOnlyStaticMembers() {
    hasOnlyStaticMembers(XJson.class, false);
  }

  @Test
  public void getObjectMapperTest() {
    ObjectMapper om = getObjectMapper();
    assertNotNull(om, "om should not be null");
  }
}
