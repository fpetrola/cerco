package com.fpetrola.cerco.hooks;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class MavenOptionsTest {

  @Test
  void theOptionsSomeoneAlreadyGaveMavenAreKeptAndWinOverTheHeap() {
    assertEquals("-Xmx1g -Xmx4g -Xss4m -Dstdout.encoding=UTF-8 -Dstderr.encoding=UTF-8",
        new MavenOptions(" -Xmx4g -Xss4m ").text());
  }

  @Test
  void withoutOptionsThereAreTheHeapAndUtf8() {
    assertEquals("-Xmx1g -Dstdout.encoding=UTF-8 -Dstderr.encoding=UTF-8", new MavenOptions(null).text());
    assertEquals("-Xmx1g -Dstdout.encoding=UTF-8 -Dstderr.encoding=UTF-8", new MavenOptions("  ").text());
  }
}
