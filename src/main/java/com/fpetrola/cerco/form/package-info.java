/**
 * Forms written in markdown that an agent fills and a person reads: the autopsies and the surface proposal. One
 * parser ({@link com.fpetrola.cerco.form.MarkdownForm}), one way to write a section
 * ({@link com.fpetrola.cerco.form.Section}), and the rules a field has to pass
 * ({@link com.fpetrola.cerco.form.FieldRule}). Only the JDK, and nothing of the packages that use it, so
 * {@code autopsy} and {@code surface} share it without depending on each other.
 */
package com.fpetrola.cerco.form;
