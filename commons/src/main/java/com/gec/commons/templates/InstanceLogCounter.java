package com.gec.commons.templates;

import static com.gec.commons.XLog.createLogger;

import org.slf4j.Logger;

import java.util.concurrent.atomic.AtomicInteger;

/**
 * <p>Template for classes that requires an instance log and counter.</p>
 * <p>POJO, DO NOT USE WITH SPRING BEANS WITHOUT @Autowired and explicit super constructors calls.</p>
 * <p>Please, prefer composition over inheritance.</p>
 */
public abstract class InstanceLogCounter {

    /**
     * <p>Public instance id, based on count.</p>
     */
    public final int instanceId;

    /**
     * <p>Protected instance log.</p>
     */
    protected final Logger log;

    /**
     * <p>info guard.</p>
     */
    protected final boolean info;

    /**
     * <p>debug guard.</p>
     */
    protected final boolean debug;

    /**
     * <p>trace guard.</p>
     */
    protected final boolean trace;

    /**
     * <p>Internal instances counter.</p>
     */
    private static final AtomicInteger counter = new AtomicInteger(0);

    /**
     * <p>Default Constructor.</p>
     */
    public InstanceLogCounter() {
        log = createLogger(getClass());
        info = log.isInfoEnabled();
        debug = log.isDebugEnabled();
        trace = log.isTraceEnabled();
        instanceId = counter.incrementAndGet();
        log.info("#{}", instanceId);
    }
}
