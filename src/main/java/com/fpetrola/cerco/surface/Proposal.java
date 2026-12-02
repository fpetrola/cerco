package com.fpetrola.cerco.surface;

import com.fpetrola.cerco.io.Attempt;
import com.fpetrola.cerco.io.TextFile;
import com.fpetrola.cerco.model.Finding;
import com.fpetrola.cerco.model.Layout;
import com.fpetrola.cerco.project.Location;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * The one open proposal to grow the seal: .cerco/surface/pending/proposal.md. cerco writes what grows, again on every whole
 * run; the agent writes why: what the sealed surface cannot do, what sealed member it considered, what the proposal
 * takes away, and the test that says what the new members promise ({@link ProposalForm}). A person reads it and signs
 * with approve.
 */
public final class Proposal {
  private final Layout layout;
  private final Seal seal;
  private final Path file;

  public Proposal(Layout layout, Seal seal) {
    this.layout = layout;
    this.seal = seal;
    this.file = layout.proposal();
  }

  /** Rewrites what grows from a whole run's unsigned findings, keeping what the agent wrote; gone when none. */
  public void settle(List<Finding> unsigned) {
    new Attempt("could not write " + file).run(() -> {
      if (unsigned.isEmpty()) {
        Files.deleteIfExists(file);
        return;
      }
      ProposalForm written = new ProposalForm(Files.isRegularFile(file) ? Files.readString(file) : "");
      Files.createDirectories(file.getParent());
      Files.writeString(file, written.rewritten("# Surface proposal", byModule(unsigned)), StandardCharsets.UTF_8);
    });
  }

  /** What the form still lacks to be read by a person; empty when it is complete. */
  public List<String> missing() {
    if (!Files.isRegularFile(file)) {
      return List.of(".cerco/surface/pending/proposal.md does not exist yet: a whole run (mvn cerco:audit) writes it");
    }
    return new ProposalForm(read()).missing(layout.root(), seal).stream()
        .map(item -> ".cerco/surface/pending/proposal.md, " + item).toList();
  }

  /**
   * Grows the seal by what is unsigned now and files the proposal, signed, as .cerco/sealed/surface/signed/<NNNN>.md,
   * where an agent cannot edit it.
   */
  public void sign(List<Finding> unsigned, String signer, LocalDate day) {
    ProposalForm written = new ProposalForm(read());
    byModule(unsigned).forEach(seal::grow);
    new Attempt("could not file " + file).run(() -> {
      Path archive = layout.seal().resolve("signed");
      Files.createDirectories(archive);
      Path signed = archive.resolve(String.format("%04d.md", filed(archive).size() + 1));
      Files.writeString(signed, written.rewritten("# Surface proposal, signed by " + signer + " on " + day,
          byModule(unsigned)), StandardCharsets.UTF_8);
      Files.deleteIfExists(file);
    });
  }

  /** Each module with the signatures it grows by, as the findings' keys carry them. */
  private Map<String, List<String>> byModule(List<Finding> unsigned) {
    return unsigned.stream().collect(Collectors.groupingBy(finding -> new Location(finding.file()).module(),
        TreeMap::new, Collectors.mapping(finding -> finding.key().spot(),
            Collectors.toList())));
  }

  /** The signed proposals filed in this directory, NNNN.md. */
  private List<Path> filed(Path directory) throws IOException {
    try (Stream<Path> files = Files.list(directory)) {
      return files.filter(one -> one.getFileName().toString().matches("\\d{4}\\.md")).toList();
    }
  }

  private String read() {
    return new TextFile(file, file.toString()).text();
  }
}
