package com.gec.commons.templates;

import com.gec.commons.templates.UseStaticLog;

import java.util.concurrent.atomic.AtomicInteger;

/**
 * <p>Template for classes that requires an static log and counter.</p>
 * <p>POJO, DO NOT USE WITH SPRING BEANS WITHOUT @Autowired and explicit super constructors calls.</p>
 * <p>Please, prefer composition over inheritance.</p>
 */
public abstract class StaticLogCounter implements UseStaticLog {

  /**
   * <p>Public instance id, based on count.</p>
   */
  public final int instanceId;

  /**
   * <p>Internal instances counter.</p>
   */
  private static final AtomicInteger counter = new AtomicInteger(0);

  /**
   * <p>Protected constructor.</p>
   */
  protected StaticLogCounter() {
    this.instanceId = counter.incrementAndGet();
    LOG.info("#{}", instanceId);
  }
}
