package com.gec.assist;

import com.gec.commons.templates.InstanceLogCounter;

import jakarta.annotation.PreDestroy;

/**
 * <p>Test class for the InstanceLogCounter.</p>
 */
public class SampleInstanceLogCounter extends InstanceLogCounter {

    public SampleInstanceLogCounter() {
        log.info("constructor");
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
