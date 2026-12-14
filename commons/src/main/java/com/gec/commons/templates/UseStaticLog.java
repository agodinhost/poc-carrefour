package com.gec.commons.templates;

import org.slf4j.Logger;

import java.lang.invoke.MethodHandles;

import static com.gec.commons.XLog.createLogger;

/**
 * <p>Interface to use an static logger.</p>
 */
public interface UseStaticLog {

  /**
   * <p>Static log.</p>
   */
  Logger LOG = createLogger(MethodHandles.lookup().lookupClass());

  /**
   * <p>info guard.</p>
   */
  boolean INFO = LOG.isInfoEnabled();

  /**
   * <p>debug guard.</p>
   */
  boolean DEBUG = LOG.isDebugEnabled();

  /**
   * <p>trace guard.</p>
   */
  boolean TRACE = LOG.isTraceEnabled();

}
