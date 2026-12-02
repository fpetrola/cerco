package com.fpetrola.cerco.engine;

import java.util.ArrayList;
import java.util.List;

/**
 * What one run has to tell besides its findings, as each step says it: notes, which inform, and problems, which only a
 * person settles and keep the run from being green. Each in the order it was said, which is the order of the report.
 */
final class RunLog {
  private final List<String> notes = new ArrayList<>();
  private final List<String> problems = new ArrayList<>();

  void note(String note) {
    notes.add(note);
  }

  void noteEach(List<String> some) {
    notes.addAll(some);
  }

  void problem(String problem) {
    problems.add(problem);
  }

  void problemEach(List<String> some) {
    problems.addAll(some);
  }

  List<String> notes() {
    return List.copyOf(notes);
  }

  List<String> problems() {
    return List.copyOf(problems);
  }
}
