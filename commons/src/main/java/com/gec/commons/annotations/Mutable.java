package com.gec.commons.annotations;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Indicates that the annotated class is intended to be mutable.
 * <p>
 * This annotation serves as a semantic marker to clarify developer intent,
 * improve code readability, and support tooling or static analysis.
 * It can be used to:
 * <ul>
 *   <li>Document that the class allows state changes after construction.</li>
 *   <li>Enable static analysis tools to enforce or validate mutability-related rules.</li>
 *   <li>Assist in code reviews and audits, especially in concurrent or security-sensitive contexts.</li>
 *   <li>Support frameworks or custom logic that treat mutable domain differently.</li>
 * </ul>
 * Note: This annotation does not enforce mutability, it does NOTHING by itself; it is intended for informational and tooling purposes.
 */
@Retention(RetentionPolicy.CLASS) // or RUNTIME if you want to inspect it via reflection
@Target(ElementType.TYPE)
public @interface Mutable {
}
