package com.gec.commons;

import static com.gec.assist.XClass.hasOnlyStaticMembers;
import static com.gec.commons.XString.firstNonBlank;
import static com.gec.commons.XString.mask;
import static com.gec.commons.XString.maskHead;
import static com.gec.commons.XString.maskTail;
import static com.gec.commons.XString.propertyMask;
import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * <p>XString utilities tests.</p>
 */
// Test fixture values repeat on purpose.
@SuppressWarnings("PMD.AvoidDuplicateLiterals")
public class XStringTest {

    @Test
    @DisplayName("XString should have only static members")
    public void shouldHaveOnlyStaticMembers() {
        hasOnlyStaticMembers(XString.class, true);
    }

    @Test
    public void test_maskHead() {

        var test = "1234567890#ABCDEF#1234567890";
        var mask1 = "***************************0";
        var mask2 = "**************************90";
        var mask3 = "*************************890";
        final var mask4 = "************************7890";

        assertEquals(mask1, maskHead(test, 1), "should be '" + mask1 + "'");
        assertEquals(mask2, maskHead(test, 2), "should be '" + mask2 + "'");
        assertEquals(mask3, maskHead(test, 3), "should be '" + mask3 + "'");
        assertEquals(mask4, maskHead(test, 4), "should be '" + mask4 + "'");

        /* error cases */
        assertEquals(null, maskHead(null, 1), "should be null");
        assertEquals("a", maskHead("a", 10), "should be null 'a'");
        assertEquals("a", maskHead("a", -10), "should be null 'a'");
    }

    @Test
    public void test_maskTail() {

        var test = "1234567890#ABCDEF#1234567890";
        var mask1 = "1***************************";
        var mask2 = "12**************************";
        var mask3 = "123*************************";
        final var mask4 = "1234************************";

        assertEquals(mask1, maskTail(test, 1), "should be '" + mask1 + "'");
        assertEquals(mask2, maskTail(test, 2), "should be '" + mask2 + "'");
        assertEquals(mask3, maskTail(test, 3), "should be '" + mask3 + "'");
        assertEquals(mask4, maskTail(test, 4), "should be '" + mask4 + "'");

        /* error cases */
        assertEquals(null, maskTail(null, 1), "should be null");
        assertEquals("a", maskTail("a", 10), "should be null 'a'");
        assertEquals("a", maskTail("a", -10), "should be null 'a'");
    }

    @Test
    public void test_mask() {

        var test = "1234567890#ABCDEF#1234567890";
        var mask1 = "1**************************0";
        var mask2 = "12************************90";
        var mask3 = "123**********************890";
        final var mask4 = "1234********************7890";

        assertEquals(mask1, mask(test, 1), "should be '" + mask1 + "'");
        assertEquals(mask2, mask(test, 2), "should be '" + mask2 + "'");
        assertEquals(mask3, mask(test, 3), "should be '" + mask3 + "'");
        assertEquals(mask4, mask(test, 4), "should be '" + mask4 + "'");

        /* error cases */
        assertEquals(null, mask(null, 1), "should be null");
        assertEquals("a", mask("a", 10), "should be null 'a'");
        assertEquals("a", mask("a", -10), "should be null 'a'");
    }

    @Test
    public void test_propertyMask_tail() {

        var prop = "SharedAccessKey=";

        var propsBase =
                "connectionString=Endpoint=sb://ngrp-dev-forecourt-service-us-servicebus.servicebus.windows.net/;" +
                        "SharedAccessKeyName=RootManageSharedAccessKey;";
        var props1 = propsBase + "SharedAccessKey=OtLotKlYbo6zn4mCC9X2P6mj9+OjVjiHk+ASbG+9DR4=";

        var mask1 = propsBase + "SharedAccessKey=O******************************************=";
        var mask2 = propsBase + "SharedAccessKey=Ot****************************************4=";
        var mask3 = propsBase + "SharedAccessKey=OtL**************************************R4=";
        final var mask4 = propsBase + "SharedAccessKey=OtLo************************************DR4=";

        assertEquals(mask1, propertyMask(props1, prop, 1), "should be '" + mask1 + "'");
        assertEquals(mask2, propertyMask(props1, prop, 2), "should be '" + mask2 + "'");
        assertEquals(mask3, propertyMask(props1, prop, 3), "should be '" + mask3 + "'");
        assertEquals(mask4, propertyMask(props1, prop, 4), "should be '" + mask4 + "'");

        /* error cases */
        assertEquals(null, propertyMask(null, prop, 1), "should be null");
        assertEquals("a", propertyMask("a", prop, 10), "should be null 'a'");
        assertEquals("a", propertyMask("a", prop, -10), "should be null 'a'");
    }

    @Test
    public void test_propertyMask_head() {

        var prop = "SharedAccessKey=";

        var propsBase =
                "connectionString=Endpoint=sb://ngrp-dev-forecourt-service-us-servicebus.servicebus.windows.net/;" +
                        "SharedAccessKeyName=RootManageSharedAccessKey;";
        var props1 = "SharedAccessKey=OtLotKlYbo6zn4mCC9X2P6mj9+OjVjiHk+ASbG+9DR4=;" + propsBase;

        var mask1 = "SharedAccessKey=O******************************************=;" + propsBase;
        var mask2 = "SharedAccessKey=Ot****************************************4=;" + propsBase;
        var mask3 = "SharedAccessKey=OtL**************************************R4=;" + propsBase;
        final var mask4 = "SharedAccessKey=OtLo************************************DR4=;" + propsBase;

        assertEquals(mask1, propertyMask(props1, prop, 1), "should be '" + mask1 + "'");
        assertEquals(mask2, propertyMask(props1, prop, 2), "should be '" + mask2 + "'");
        assertEquals(mask3, propertyMask(props1, prop, 3), "should be '" + mask3 + "'");
        assertEquals(mask4, propertyMask(props1, prop, 4), "should be '" + mask4 + "'");

        /* error cases */
        assertEquals(null, propertyMask(null, prop, 1), "should be null");
        assertEquals("a", propertyMask("a", prop, 10), "should be null 'a'");
        assertEquals("a", propertyMask("a", prop, -10), "should be null 'a'");
    }

    @Test
    public void test_propertyMask_no_key() {

        var prop = "UnsharedAccessKey=";
        var propsBase =
                "connectionString=Endpoint=sb://ngrp-dev-forecourt-service-us-servicebus.servicebus.windows.net/;" +
                        "SharedAccessKeyName=RootManageSharedAccessKey;";
        var props1 = "SharedAccessKey=OtLotKlYbo6zn4mCC9X2P6mj9+OjVjiHk+ASbG+9DR4=;" + propsBase;

        assertEquals(props1, propertyMask(props1, prop, 1), "should be '" + props1 + "'");
    }

    @Test
    public void test_firstNonBlank() {

        assertEquals(null, firstNonBlank(), "should be null");
        assertEquals(null, firstNonBlank(null, "   ", ""), "should be null");
        assertEquals("value", firstNonBlank(null, " ", " value ", "other"), "should be 'value'");
    }

    @Test
    public void test_propertyMask_no_equals() {

        var prop = "SharedAccessKey";
        var propsBase =
                "connectionString=Endpoint=sb://ngrp-dev-forecourt-service-us-servicebus.servicebus.windows.net/;" +
                        "SharedAccessKeyName=RootManageSharedAccessKey;";
        var props1 = "SharedAccessKey-OtLotKlYbo6zn4mCC9X2P6mj9+OjVjiHk+ASbG+9DR4-;" + propsBase;

        assertEquals(props1, propertyMask(props1, prop, 1), "should be '" + props1 + "'");
    }

}
