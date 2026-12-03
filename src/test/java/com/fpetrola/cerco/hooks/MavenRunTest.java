package com.fpetrola.cerco.hooks;

import static org.junit.jupiter.api.Assertions.assertTrue;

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
    String opts = new MavenRun(mvn.toString(), root).run("quick", "").report();
    assertTrue(opts.contains("-Dstdout.encoding=UTF-8 -Dstderr.encoding=UTF-8"), opts);
    assertTrue(opts.contains("-Xmx1g"), opts);
  }
}
