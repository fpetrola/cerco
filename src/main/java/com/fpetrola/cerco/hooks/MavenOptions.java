package com.fpetrola.cerco.hooks;

/**
 * The JVM options Maven runs a gate goal with, built on the ones already in its environment: a heap for the gate
 * first, then those (so a heap someone set wins), then UTF-8 on the JVM's stdout and stderr, which is what the hook
 * decodes Maven's output as whatever the locale.
 */
public record MavenOptions(String inherited) {

  public String text() {
    String kept = inherited == null || inherited.isBlank() ? "" : inherited.strip() + " ";
    return "-Xmx1g " + kept + "-Dstdout.encoding=UTF-8 -Dstderr.encoding=UTF-8";
  }
}
