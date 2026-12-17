package com.gec.assist;

import static com.gec.commons.XLog.createLogger;
import static com.gec.commons.XLog.getInstanceId;

import org.slf4j.Logger;

import jakarta.annotation.PreDestroy;

/**
 * <p>Test class for the XLog, as instance log.</p>
 */
public class SampleXLogInstance {

    public final int instanceId = getInstanceId(SampleXLogInstance.class);

    private final Logger log = createLogger(SampleXLogInstance.class);
    private final boolean trace = log.isTraceEnabled();
    private final boolean debug = log.isDebugEnabled();
    private final boolean info = log.isInfoEnabled();

    public SampleXLogInstance() {
        log.info("constructor#{}", instanceId);
    }

    @PreDestroy
    public void destroy() {
        log.info("destroy");
    }

    public void doSomethingTrace() {
        if(trace) log.trace("doSomethingTrace");
    }

    public void doSomethingDebug() {
        if(debug) log.debug("doSomethingDebug");
    }

    public void doSomethingInfo() {
        if(info) log.info("doSomethingInfo");
    }

    public void doSomethingWarn() {
        log.warn("doSomethingWarn");
    }

    public void doSomethingError() {
        log.error("doSomethingError");
    }
}
