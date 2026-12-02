package com.fpetrola.cerco.maven;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

import com.fpetrola.cerco.model.Settings;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** What a goal works with, made once per execution, the first time it is asked for. */
class MojoContextTest {
  private final Clock clock = Clock.fixed(Instant.parse("2026-11-13T00:00:00Z"), ZoneOffset.UTC);

  @Test
  void theSettingsAndTheWorkspaceAreMadeOnceAndOnlyWhenAsked(@TempDir Path root) {
    AtomicInteger read = new AtomicInteger();
    MojoContext context = new MojoContext(root, () -> {
      read.incrementAndGet();
      return Settings.DEFAULTS;
    }, () -> "1.0", clock, List::of);
    assertEquals(root, context.layout().root());
    assertEquals(0, read.get());
    assertSame(context.workspace(), context.workspace());
    assertSame(context.settings(), context.settings());
    assertSame(context.scopes(), context.scopes());
    assertEquals(1, read.get());
    assertSame(clock, context.clock());
  }

  @Test
  void aSupplierIsAskedOnce() {
    AtomicInteger asked = new AtomicInteger();
    Once<Integer> once = new Once<>(asked::incrementAndGet);
    assertEquals(1, once.get());
    assertEquals(1, once.get());
    assertEquals(1, asked.get());
  }
}
