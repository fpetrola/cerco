package com.fpetrola.cerco.approval;

import com.fpetrola.cerco.engine.Scope;
import com.fpetrola.cerco.engine.Signing;
import com.fpetrola.cerco.engine.Workspace;
import com.fpetrola.cerco.exemptions.Loaded;
import com.fpetrola.cerco.form.MarkdownForm;
import com.fpetrola.cerco.io.Attempt;
import com.fpetrola.cerco.model.Finding;
import com.fpetrola.cerco.model.Layout;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import java.util.function.Supplier;

/**
 * A person signs the exemptions and the configuration as they stand, and accepts what only a person can about cerco
 * itself (a rule gone, defaults changed, findings a changed rule stopped seeing), the autopsies that say no rule could
 * catch their case, and the surface a complete proposal asks for, as the code offers it now. Everything is shown on
 * the ballot first; nothing is written unless the answer is exactly yes.
 */
public final class ApprovalSession {
  private static final String PROPOSAL = ".cerco/surface/pending/proposal.md";
  private final Workspace workspace;
  private final Path proposal;
  private final Clock clock;

  public ApprovalSession(Workspace workspace, Layout layout, Clock clock) {
    this.workspace = workspace;
    this.proposal = layout.proposal();
    this.clock = clock;
  }

  /**
   * Shows the person what they sign over the whole reactor, asks, and signs in their name when they say yes. The
   * reactor is read when the surface is shown, after the exemptions loaded and the rest was announced.
   */
  public void approve(Supplier<Scope> reactor, Ballot ballot, String approver) throws ApprovalRefused {
    Signing signing = workspace.signing();
    Loaded loaded = signing.load();
    if (!loaded.problems().isEmpty()) {
      throw new ApprovalRefused("cerco: the exemptions cannot be approved as they are:\n  - "
          + String.join("\n  - ", loaded.problems()));
    }
    List<String> awaiting = announced(loaded, ballot);
    List<Finding> unsigned = surfaceToSign(reactor, ballot);
    if (!ballot.answer("Type 'yes' to approve: ").strip().equalsIgnoreCase("yes")) {
      throw new ApprovalRefused("cerco: not approved, nothing was written to " + signing.approvalFile()
          + " (the answer has to be exactly 'yes')");
    }
    signed(loaded, awaiting, unsigned, approver);
    ballot.show(String.format("cerco: approved and recorded in %s; commit it%n", signing.approvalFile()));
  }

  /** Writes the signature, accepts what the person read, and grows the seal by what they signed of the surface. */
  private void signed(Loaded loaded, List<String> awaiting, List<Finding> unsigned, String approver) {
    LocalDate today = LocalDate.now(clock);
    workspace.signing().approve(loaded, approver, today);
    workspace.witness().accept();
    workspace.autopsies().accept(awaiting);
    if (!unsigned.isEmpty()) {
      workspace.proposal().sign(unsigned, approver, today);
    }
  }

  /** The exemptions, the configuration, what a changed cerco asks a person to accept, and the autopsies waiting. */
  private List<String> announced(Loaded loaded, Ballot ballot) {
    ballot.show(String.format("%ncerco: you are about to sign%n"));
    loaded.exemptions().forEach(exemption -> ballot.show(String.format("  %s%n", exemption.describe())));
    if (loaded.exemptions().isEmpty()) {
      ballot.show(String.format("  (no exemptions)%n"));
    }
    ballot.show(String.format("  configuration: %s%n", workspace.signing().configuration()));
    workspace.witness().problems().forEach(problem -> ballot.show(String.format("  and accept: %s%n", problem)));
    List<String> awaiting = workspace.autopsies().settle().awaiting();
    awaiting.forEach(id -> ballot.show(String.format(
        "  and file, as no rule could catch it: .cerco/autopsies/pending/%s.md%n", id)));
    return awaiting;
  }

  /** The surface a complete proposal asks for, shown with the proposal and with what left the seal since. */
  private List<Finding> surfaceToSign(Supplier<Scope> reactor, Ballot ballot) throws ApprovalRefused {
    List<Finding> unsigned = workspace.engine().run(reactor.get()).awaitingSignature();
    if (!unsigned.isEmpty()) {
      ballot.show(String.format("  and grow the sealed surface, as " + PROPOSAL + " asks:%n%s%n",
          MarkdownForm.parse(proposalText()).withoutGuidance()));
    }
    if (unsigned.isEmpty() && Files.isRegularFile(proposal)) {
      ballot.show(String.format("  but not " + PROPOSAL + ", which is not complete; the seal stays as it is:%n"));
      workspace.proposal().missing().forEach(item -> ballot.show(String.format("    - %s%n", item)));
    }
    workspace.droppedFromSeal().forEach(gone -> ballot.show(String.format(
        "  noting what left the seal since the last signature: %s%n", gone)));
    return unsigned;
  }

  private String proposalText() throws ApprovalRefused {
    String failure = "cerco: could not read " + PROPOSAL;
    return new Attempt(failure).getOrThrow(() -> Files.readString(proposal),
        cause -> new ApprovalRefused(failure, cause));
  }
}
