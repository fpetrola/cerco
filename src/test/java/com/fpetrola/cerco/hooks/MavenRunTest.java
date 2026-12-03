package com.fpetrola.cerco.hooks;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class MavenRunTest {

  @Test
  void mavensJvmSpeaksUtf8WhateverTheLocale(@TempDir Path root) throws Exception {
    Path mvn = root.resolve("mvn");
    Files.writeString(mvn, "#!/bin/sh\ncat > /dev/null\necho \"$MAVEN_OPTS\"\nexit 1\n");
    mvn.toFile().setExecutable(true);
    assertEquals("-Xmx1g -Dstdout.encoding=UTF-8 -Dstderr.encoding=UTF-8\n",
        new MavenRun(mvn.toString(), root).run("quick", "").report());
  }

  @Test
  void theMavenOptsAroundTheHookNeverReachTheGate(@TempDir Path root) {
    ProcessBuilder inherited = new ProcessBuilder();
    inherited.environment().put("MAVEN_OPTS", "-Dcerco.skip=true");
    ProcessBuilder launched = new MavenRun("mvn", root).launching(inherited, "audit");
    assertEquals("-Xmx1g -Dstdout.encoding=UTF-8 -Dstderr.encoding=UTF-8", launched.environment().get("MAVEN_OPTS"));
    assertEquals("com.github.fpetrola:cerco:audit", launched.command().get(launched.command().size() - 1));
  }
}
