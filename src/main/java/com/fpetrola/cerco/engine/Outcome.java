package com.fpetrola.cerco.engine;

import com.fpetrola.cerco.autopsy.Owed;
import com.fpetrola.cerco.model.Finding;
import java.util.ArrayList;
import java.util.List;

/**
 * Everything one run has to say. Green means nothing new, no autopsy owed for what was fixed, and nothing wrong with
 * the exemptions or the approval. What awaits signature is the surface a complete proposal asks for: not the
 * agent's to fix, so not fresh, but a problem until a person signs it. What waits for a person is always one of the
 * problems, each problem waited for at most as many times as it is said.
 */
public record Outcome(String label, int parsed, List<Finding> fresh, List<Finding> exempted, int solved, int frozen,
    List<Owed> owed, List<String> notes, List<String> problems, long millis, List<Finding> awaitingSignature,
    List<Waiting> forPerson) {

  public Outcome {
    left(problems, forPerson);
  }

  public boolean green() {
    return fresh.isEmpty() && owed.isEmpty() && problems.isEmpty();
  }

  /** The problems no person waits for, in the order they were said: the agent's, or no one's in particular. */
  public List<String> otherProblems() {
    return left(problems, forPerson);
  }

  /** Whether the run is red and all of it waits for a person: nothing new, no autopsy owed, no other problem. */
  public boolean onlyAPersonCanClear() {
    return !green() && fresh.isEmpty() && owed.isEmpty() && otherProblems().isEmpty();
  }

  /** The files a person edits before signing for what waits for them, each once, in the order they first wait. */
  public List<String> editedFirst() {
    return forPerson.stream().flatMap(waiting -> waiting.editedFirst().stream()).distinct().toList();
  }

  /** Whether a note of this run says this. */
  public boolean noted(String said) {
    return notes.stream().anyMatch(note -> note.contains(said));
  }

  /** The problems once each waited-for one is taken out; a waited-for one that is not there is a mistake. */
  private static List<String> left(List<String> problems, List<Waiting> forPerson) {
    List<String> left = new ArrayList<>(problems);
    for (Waiting waiting : forPerson) {
      if (!left.remove(waiting.problem())) {
        throw new IllegalArgumentException("what waits for a person is not a problem of the run: " + waiting);
      }
    }
    return List.copyOf(left);
  }
}
