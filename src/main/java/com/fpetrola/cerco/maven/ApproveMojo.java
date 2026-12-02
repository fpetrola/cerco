package com.fpetrola.cerco.maven;

import com.fpetrola.cerco.engine.Signing;
import com.fpetrola.cerco.engine.Workspace;
import com.fpetrola.cerco.exemptions.Loaded;
import com.fpetrola.cerco.form.MarkdownForm;
import com.fpetrola.cerco.io.Attempt;
import com.fpetrola.cerco.io.Terminal;
import com.fpetrola.cerco.model.Finding;
import java.io.Console;
import java.nio.file.Files;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.apache.maven.plugin.MojoFailureException;
import org.apache.maven.plugins.annotations.Mojo;

/**
 * A person signs the exemptions and the configuration as they stand, and accepts what only a person can about cerco
 * itself (a rule gone, defaults changed, findings a changed rule stopped seeing), and the surface a complete
 * proposal asks for, as the code offers it now. It insists on a terminal: an
 * agent's shell has none, which is the point.
 */
@Mojo(name = "approve", aggregator = true)
public final class ApproveMojo extends AbstractCercoMojo {

  @Override
  protected void run() throws MojoFailureException {
    if (!new Terminal().interactive()) {
      throw new MojoFailureException("cerco: approval needs a person at a terminal. This shell has none, so this is "
          + "not the place: fix the findings, and if an exemption is really warranted, ask a human to run "
          + "`mvn cerco:approve` themselves.");
    }
    Workspace workspace = workspace();
    Signing signing = workspace.signing();
    Loaded loaded = signing.load();
    if (!loaded.problems().isEmpty()) {
      throw new MojoFailureException("cerco: the exemptions cannot be approved as they are:\n  - "
          + String.join("\n  - ", loaded.problems()));
    }
    Console console = System.console();
    console.printf("%ncerco: you are about to sign%n");
    loaded.exemptions().forEach(exemption -> console.printf("  %s%n", exemption.describe()));
    if (loaded.exemptions().isEmpty()) {
      console.printf("  (no exemptions)%n");
    }
    console.printf("  configuration: %s%n", settings().isDefault() ? "defaults" : settings().fingerprint());
    workspace.witness().problems().forEach(problem -> console.printf("  and accept: %s%n", problem));
    List<String> awaiting = workspace.autopsies().settle().awaiting();
    awaiting.forEach(id -> console.printf("  and file, as no rule could catch it: .cerco/autopsies/pending/%s.md%n", id));
    List<Finding> unsigned = surfaceToSign(workspace, console);
    String answer = Optional.ofNullable(console.readLine("Type 'yes' to approve: ")).orElse("");
    if (!answer.strip().equalsIgnoreCase("yes")) {
      throw new MojoFailureException("cerco: not approved, nothing was written to " + signing.approvalFile()
          + " (the answer has to be exactly 'yes')");
    }
    signing.approve(loaded, approver(), LocalDate.now());
    workspace.witness().accept();
    workspace.autopsies().accept(awaiting);
    if (!unsigned.isEmpty()) {
      workspace.proposal().sign(unsigned, approver(), LocalDate.now());
    }
    console.printf("cerco: approved and recorded in %s; commit it%n", signing.approvalFile());
  }

  /** The surface a complete proposal asks for, shown with the proposal and with what left the seal since. */
  private List<Finding> surfaceToSign(Workspace workspace, Console console) throws MojoFailureException {
    List<Finding> unsigned = workspace.engine().run(reactor()).awaitingSignature();
    if (!unsigned.isEmpty()) {
      console.printf("  and grow the sealed surface, as .cerco/surface/pending/proposal.md asks:%n%s%n",
          MarkdownForm.parse(proposalText()).withoutGuidance());
    }
    if (unsigned.isEmpty() && Files.isRegularFile(layout().proposal())) {
      console.printf("  but not .cerco/surface/pending/proposal.md, which is not complete; the seal stays as it is:%n");
      workspace.proposal().missing().forEach(item -> console.printf("    - %s%n", item));
    }
    workspace.seal().dropped().forEach(gone -> console.printf("  noting what left the seal since the last signature: %s%n", gone));
    return unsigned;
  }

  private String proposalText() throws MojoFailureException {
    String failure = "cerco: could not read .cerco/surface/pending/proposal.md";
    return new Attempt(failure).getOrThrow(() -> Files.readString(layout().proposal()),
        cause -> new MojoFailureException(failure, cause));
  }

  private String approver() {
    return Optional.ofNullable(System.getenv("GIT_AUTHOR_NAME")).orElse(System.getProperty("user.name", "someone"));
  }
}
