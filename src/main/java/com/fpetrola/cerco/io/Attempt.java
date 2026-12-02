package com.fpetrola.cerco.io;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.function.Function;

/**
 * One thing done on disk or with a process that may fail, and the words that say so: a failure comes out as an
 * {@link UncheckedIOException} with exactly that message and the original cause.
 */
public final class Attempt {
  private final String failure;

  public Attempt(String failure) {
    this.failure = failure;
  }

  /** What the action answers. */
  public <T> T get(Action<T> action) {
    return getOrThrow(action, cause -> new UncheckedIOException(failure, cause));
  }

  /** What the action answers, or what its failure becomes when a failure is an answer too. */
  public <T> T getOr(Action<T> action, Function<IOException, T> otherwise) {
    try {
      return action.get();
    } catch (IOException e) {
      return otherwise.apply(e);
    }
  }

  /** What the action answers; a failure is thrown as the exception the caller makes of it. */
  public <T, X extends Exception> T getOrThrow(Action<T> action, Function<IOException, X> failed) throws X {
    try {
      return action.get();
    } catch (IOException e) {
      throw failed.apply(e);
    }
  }

  /** Does the step; a failure is thrown as the exception the caller makes of it. */
  public <X extends Exception> void runOrThrow(Step step, Function<IOException, X> failed) throws X {
    getOrThrow(() -> {
      step.run();
      return failure;
    }, failed);
  }

  public void run(Step step) {
    get(() -> {
      step.run();
      return failure;
    });
  }

  /** Something that answers, or fails with an IOException. */
  @FunctionalInterface
  public interface Action<T> {
    T get() throws IOException;
  }

  /** Something that is done, or fails with an IOException. */
  @FunctionalInterface
  public interface Step {
    void run() throws IOException;
  }
}
