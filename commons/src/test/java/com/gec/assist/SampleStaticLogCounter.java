package com.gec.assist;

import com.gec.commons.templates.StaticLogCounter;

import jakarta.annotation.PreDestroy;

/**
 * <p>Test class for the StaticLogCounter.</p>
 */
public class SampleStaticLogCounter extends StaticLogCounter {

    public SampleStaticLogCounter() {
        LOG.info("constructor");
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
