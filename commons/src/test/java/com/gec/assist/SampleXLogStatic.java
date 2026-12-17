package com.gec.assist;

import static com.gec.commons.XLog.createLogger;
import static com.gec.commons.XLog.getInstanceId;

import org.slf4j.Logger;

import jakarta.annotation.PreDestroy;

/**
 * <p>Test class for the XLog, as static log.</p>
 */
public class SampleXLogStatic {

    public static final int instanceId = getInstanceId(SampleXLogStatic.class);

    private static final Logger LOG = createLogger(SampleXLogStatic.class);
    private static final boolean TRACE = LOG.isTraceEnabled();
    private static final boolean DEBUG = LOG.isDebugEnabled();
    private static final boolean INFO = LOG.isInfoEnabled();

    public SampleXLogStatic() {
        LOG.info("constructor#{}", instanceId);
    }

    @PreDestroy
    public void destroy() {
        LOG.info("destroy");
    }

    public void doSomethingTrace() {
        if(TRACE) LOG.trace("doSomethingTrace");
    }

    public void doSomethingDebug() {
        if(DEBUG) LOG.debug("doSomethingDebug");
    }

    public void doSomethingInfo() {
        if(INFO) LOG.info("doSomethingInfo");
    }

    public void doSomethingWarn() {
        LOG.warn("doSomethingWarn");
    }

    public void doSomethingError() {
        LOG.error("doSomethingError");
    }

}
