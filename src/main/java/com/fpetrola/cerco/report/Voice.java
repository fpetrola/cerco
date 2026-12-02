package com.fpetrola.cerco.report;

/** Where a verdict is said, at three volumes: what passed, what passes with a warning, and what stops the build. */
public interface Voice {

  void info(String text);

  void warn(String text);

  void error(String text);
}
