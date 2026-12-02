package com.fpetrola.cerco.io;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.io.IOException;
import java.io.UncheckedIOException;
import org.junit.jupiter.api.Test;

class AttemptTest {

  @Test
  void answersWhatTheActionAnswers() {
    assertEquals("done", new Attempt("could not do it").get(() -> "done"));
  }

  @Test
  void aFailureIsSaidTheWayTheCallerNamesIt() {
    IOException cause = new IOException("disk gone");
    UncheckedIOException thrown = assertThrows(UncheckedIOException.class,
        () -> new Attempt("could not write the baseline file f").run(() -> {
          throw cause;
        }));
    assertEquals("could not write the baseline file f", thrown.getMessage());
    assertSame(cause, thrown.getCause());
  }

  @Test
  void aFailureCanBeAnAnswer() {
    assertEquals("unreadable: gone", new Attempt("unused").getOr(() -> {
      throw new IOException("gone");
    }, cause -> "unreadable: " + cause.getMessage()));
  }

  @Test
  void aFailureCanBeThrownAsTheCallerMakesIt() {
    IOException cause = new IOException("disk gone");
    Exception thrown = assertThrows(Exception.class, () -> new Attempt("unused").runOrThrow(() -> {
      throw cause;
    }, failed -> new Exception("could not write settings", failed)));
    assertEquals("could not write settings", thrown.getMessage());
    assertSame(cause, thrown.getCause());
  }
}
