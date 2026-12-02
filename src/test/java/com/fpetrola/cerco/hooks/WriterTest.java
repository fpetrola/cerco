package com.fpetrola.cerco.hooks;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

class WriterTest {

  private List<String> words(String line) {
    return List.of(line.split(" "));
  }

  @Test
  void eachWriterKnowsItsOwnCommandOnly() {
    assertTrue(new GitWriter().writes("git", words("git checkout x")));
    assertFalse(new GitWriter().writes("git", words("git status")));
    assertFalse(new GitWriter().writes("sed", words("sed checkout")));
    assertTrue(new FindWriter().writes("find", words("find . -delete")));
    assertFalse(new FindWriter().writes("xargs", words("xargs -delete")));
    assertTrue(new InPlaceWriter().writes("perl", words("perl -pi -e x")));
    assertFalse(new InPlaceWriter().writes("awk", words("awk -i inplace x")));
    assertTrue(new NamedWriter(Set.of("rm")).writes("rm", words("rm x")));
    assertFalse(new NamedWriter(Set.of("rm")).writes("ls", words("ls rm")));
    assertTrue(new XargsWriter(Set.of("rm")).writes("xargs", words("xargs rm")));
    assertFalse(new XargsWriter(Set.of("rm")).writes("rm", words("rm xargs")));
  }
}
