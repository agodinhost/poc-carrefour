package com.gec.commons;

import static com.gec.assist.XClass.hasOnlyStaticMembers;
import static com.gec.commons.XObjMapper.createObjectMapper;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * <p>XObjMapper utilities tests.</p>
 */
public class XObjMapperTest {

    @Test
    @DisplayName("XObjMapper should have only static members")
    public void shouldHaveOnlyStaticMembers() {
        hasOnlyStaticMembers(XObjMapper.class, false);
    }

    @Test
    @DisplayName("XObjMapper createObjectMapper returns a configured mapper")
    public void createObjectMapperTest() {
        ObjectMapper om = createObjectMapper();
        assertNotNull(om, "om should not be null");
    }
}