package com.fpetrola.cerco.maven;

import com.fpetrola.cerco.approval.Ballot;
import java.io.Console;
import java.util.Optional;

/** The person at the terminal approve insists on: shown the text as it is, answering at the prompt. */
final class ConsoleBallot implements Ballot {
  private final Console console;

  ConsoleBallot(Console console) {
    this.console = console;
  }

  @Override
  public void show(String text) {
    console.printf("%s", text);
  }

  @Override
  public String answer(String prompt) {
    return Optional.ofNullable(console.readLine("%s", prompt)).orElse("");
  }
}
