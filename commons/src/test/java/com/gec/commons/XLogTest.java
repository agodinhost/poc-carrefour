package com.gec.commons;

import static com.gec.assist.XClass.hasOnlyStaticMembers;
import static com.gec.commons.XLog.getInstanceCount;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;

import com.gec.assist.SampleXLogInstance;
import com.gec.assist.SampleXLogStatic;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * <p>XLog utilities tests.</p>
 */
// Test fixture values repeat on purpose.
@SuppressWarnings("PMD.AvoidDuplicateLiterals")
public class XLogTest {

    @Test
    @DisplayName("XLog should have only static members")
    public void shouldHaveOnlyStaticMembers() {
        hasOnlyStaticMembers(XLog.class, true);
    }

    @Test
    @DisplayName("test XLogInstance")
    public void test_XLogInstance() {

        assertDoesNotThrow(() -> {

            assertEquals(0, getInstanceCount(SampleXLogInstance.class), "should be 0");

            SampleXLogInstance test = new SampleXLogInstance();
            test.doSomethingTrace();
            test.doSomethingDebug();
            test.doSomethingWarn();
            test.doSomethingInfo();
            test.doSomethingError();

            assertEquals(1, getInstanceCount(SampleXLogInstance.class), "should be 1");

            test = new SampleXLogInstance();
            test.doSomethingTrace();
            test.doSomethingDebug();
            test.doSomethingWarn();
            test.doSomethingInfo();
            test.doSomethingError();

            assertEquals(2, getInstanceCount(SampleXLogInstance.class), "should be 2");

            test = new SampleXLogInstance();
            test.doSomethingTrace();
            test.doSomethingDebug();
            test.doSomethingWarn();
            test.doSomethingInfo();
            test.doSomethingError();

            assertEquals(3, getInstanceCount(SampleXLogInstance.class), "should be 3");

        });
    }

    @Test
    @DisplayName("test XLogStatic")
    public void test_XLogStatic() {

        assertDoesNotThrow(() -> {

            assertEquals(0, getInstanceCount(SampleXLogStatic.class), "should be 0");

            SampleXLogStatic test = new SampleXLogStatic();
            test.doSomethingTrace();
            test.doSomethingDebug();
            test.doSomethingWarn();
            test.doSomethingInfo();
            test.doSomethingError();

            assertEquals(1, getInstanceCount(SampleXLogStatic.class), "should be 1");

            test = new SampleXLogStatic();
            test.doSomethingTrace();
            test.doSomethingDebug();
            test.doSomethingWarn();
            test.doSomethingInfo();
            test.doSomethingError();

            assertEquals(1, getInstanceCount(SampleXLogStatic.class), "should be 1");

            test = new SampleXLogStatic();
            test.doSomethingTrace();
            test.doSomethingDebug();
            test.doSomethingWarn();
            test.doSomethingInfo();
            test.doSomethingError();

            assertEquals(1, getInstanceCount(SampleXLogStatic.class), "should be 1");

        });
    }

}
