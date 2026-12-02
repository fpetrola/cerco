package com.fpetrola.cerco.approval;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.fpetrola.cerco.engine.FullScope;
import com.fpetrola.cerco.engine.Scope;
import com.fpetrola.cerco.engine.Workspace;
import com.fpetrola.cerco.model.Layout;
import com.fpetrola.cerco.model.Settings;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** The script of approve without a terminal: a ballot that answers what it is told to, a fixed day, a named person. */
class ApprovalSessionTest {
  private final Clock clock = Clock.fixed(Instant.parse("2026-11-13T00:00:00Z"), ZoneOffset.UTC);

  /** Writes down what the session shows and answers the prompt with one answer. */
  private static final class Answering implements Ballot {
    private final StringBuilder shown = new StringBuilder();
    private final String answer;

    Answering(String answer) {
      this.answer = answer;
    }

    @Override
    public void show(String text) {
      shown.append(text);
    }

    @Override
    public String answer(String prompt) {
      shown.append(prompt).append(answer).append('\n');
      return answer;
    }
  }

  private Scope nothing() {
    return new FullScope("reactor", List.of());
  }

  /** A session over a project frozen as it stands (approving one never frozen fails in the witness, as it did). */
  private ApprovalSession session(Path root) {
    Workspace workspace = new Workspace(new Layout(root), Settings.DEFAULTS, "1.0", clock);
    workspace.engine().freeze(nothing());
    return new ApprovalSession(workspace, new Layout(root), clock);
  }

  @Test
  void aPersonWhoAnswersYesSignsAndIsToldWhere(@TempDir Path root) throws ApprovalRefused, IOException {
    Answering ballot = new Answering(" Yes ");
    session(root).approve(this::nothing, ballot, "a person");
    Path approved = root.resolve(".cerco/sealed/approved");
    assertTrue(Files.readString(approved).contains("a person"));
    assertTrue(Files.readString(approved).contains("2026-11-13"));
    assertEquals(String.format("%ncerco: you are about to sign%n  (no exemptions)%n  configuration: defaults%n")
        + "Type 'yes' to approve:  Yes \n" + String.format("cerco: approved and recorded in %s; commit it%n",
            approved), ballot.shown.toString());
  }

  @Test
  void anyOtherAnswerIsRefusedAndWritesNothing(@TempDir Path root) {
    ApprovalRefused refused = assertThrows(ApprovalRefused.class,
        () -> session(root).approve(this::nothing, new Answering("y"), "a person"));
    assertEquals("cerco: not approved, nothing was written to " + root.resolve(".cerco/sealed/approved")
        + " (the answer has to be exactly 'yes')", refused.getMessage());
    assertFalse(Files.exists(root.resolve(".cerco/sealed/approved")));
  }

  @Test
  void exemptionsThatDoNotLoadAreRefusedBeforeAnythingIsShown(@TempDir Path root) throws IOException {
    Files.createDirectories(root.resolve(".cerco/sealed"));
    Files.writeString(root.resolve(".cerco/sealed/exemptions.yaml"), "exemptions:\n  - rule: no-such-rule\n");
    Answering ballot = new Answering("yes");
    ApprovalRefused refused = assertThrows(ApprovalRefused.class,
        () -> session(root).approve(this::nothing, ballot, "a person"));
    assertTrue(refused.getMessage().startsWith("cerco: the exemptions cannot be approved as they are:\n  - "));
    assertEquals("", ballot.shown.toString());
  }
}
