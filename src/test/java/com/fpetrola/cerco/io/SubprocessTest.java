package com.fpetrola.cerco.io;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.io.UncheckedIOException;
import java.util.List;
import org.junit.jupiter.api.Test;

class SubprocessTest {

  @Test
  void answersTheOutputAndTheExitCode() {
    Subprocess.Exit exit = new Subprocess(new ProcessBuilder(List.of("echo", "hello")), "could not run echo",
        "interrupted while running echo").run("");
    assertEquals(0, exit.code());
    assertEquals("hello\n", exit.output());
  }

  @Test
  void leavesTheInputAloneWhenGivenNone() {
    Subprocess.Exit exit = new Subprocess(new ProcessBuilder(List.of("sh", "-c", "exit 0")), "could not run sh",
        "interrupted").run();
    assertEquals(new Subprocess.Exit(0, ""), exit);
  }

  @Test
  void feedsItsInputAndKeepsAFailingCode() {
    Subprocess.Exit exit = new Subprocess(new ProcessBuilder(List.of("sh", "-c", "cat; exit 3")), "could not run sh",
        "interrupted").run("fed in");
    assertEquals(3, exit.code());
    assertEquals("fed in", exit.output());
  }

  @Test
  void aCommandThatCannotStartIsSaidAsTheCallerNamesIt() {
    UncheckedIOException thrown = assertThrows(UncheckedIOException.class, () -> new Subprocess(
        new ProcessBuilder(List.of("/no/such/command/anywhere")), "could not run Maven as /no/such",
        "interrupted while waiting for Maven").run(""));
    assertEquals("could not run Maven as /no/such", thrown.getMessage());
  }
}
