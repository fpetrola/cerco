package com.fpetrola.cerco.maven;

import com.fpetrola.cerco.report.Voice;
import org.apache.maven.plugin.logging.Log;

/** A verdict said in Maven's log. */
final class LogVoice implements Voice {
  private final Log log;

  LogVoice(Log log) {
    this.log = log;
  }

  @Override
  public void info(String text) {
    log.info(text);
  }

  @Override
  public void warn(String text) {
    log.warn(text);
  }

  @Override
  public void error(String text) {
    log.error(text);
  }
}
