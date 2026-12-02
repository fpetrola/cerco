package com.fpetrola.cerco.surface;

import com.fpetrola.cerco.form.AtLeast;
import com.fpetrola.cerco.form.MarkdownForm;
import com.fpetrola.cerco.form.NoneWithReason;
import com.fpetrola.cerco.form.Section;
import com.fpetrola.cerco.io.TextFile;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.regex.MatchResult;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * What a surface proposal says: what grows, as cerco wrote it, and why, as the agent wrote it. It is rewritten with
 * what grows now, keeping what the agent wrote, and it says what it still lacks to be read by a person.
 */
final class ProposalForm {
  private static final String GROWS = "Grows";
  private static final String NEED = "Need";
  private static final String CONSIDERED = "Considered";
  private static final String REMOVES = "Removes";
  private static final String CONTRACT = "Contract";
  private static final int NEED_LENGTH = 150;
  private static final int NONE_LENGTH = 40;
  private static final Pattern MEMBER = Pattern.compile("[\\w.$]+#[\\w<>$]+");
  private static final Pattern PATH = Pattern.compile("[\\w./-]+\\.java");
  private final MarkdownForm form;

  ProposalForm(String text) {
    this.form = MarkdownForm.parse(text);
  }

  /** The form under this title, Grows as these modules and signatures, the agent's sections as written. */
  String rewritten(String title, Map<String, List<String>> byModule) {
    StringBuilder grows = new StringBuilder();
    byModule.forEach((module, signatures) -> {
      grows.append("- ").append(module.isEmpty() ? "the project" : module).append('\n');
      signatures.forEach(signature -> grows.append("  - `").append(signature).append("`\n"));
    });
    return title + "\n\n<!-- cerco rewrites Grows on every whole run. Fill the other sections; a person reads them "
        + "and signs with mvn cerco:approve, or says no and the members are taken back. -->\n\n"
        + new Section(GROWS, grows.toString().stripTrailing()).render()
        + written(NEED, "What the sealed surface cannot do that the task needs, in " + NEED_LENGTH
            + " characters or more.")
        + written(CONSIDERED, "At least one sealed member, written Type#member, and why it falls short. "
            + "When nothing is sealed yet in the modules that grow: `none:` and why.")
        + written(REMOVES, "The sealed members this proposal takes away, or `none`.")
        + written(CONTRACT, "The path of an existing test under src/test that says what the new members promise.");
  }

  private String written(String heading, String guidance) {
    return new Section(heading, form.body(heading)).guidedBy(guidance).render();
  }

  /** What the form still lacks to be read by a person, with the project's tests and the seal to check it against. */
  List<String> missing(Path root, Seal seal) {
    List<String> missing = new ArrayList<>();
    if (!new AtLeast(NEED_LENGTH).admits(form.body(NEED))) {
      missing.add(NEED + ": what the sealed surface cannot do, in " + NEED_LENGTH + " characters or more");
    }
    if (!considered(form.body(CONSIDERED), seal)) {
      missing.add(CONSIDERED + ": a sealed member, written Type#member as the seal has it, and why it falls short; "
          + "`none:` and why, in " + NONE_LENGTH + " characters or more, only when nothing is sealed yet in the "
          + "modules that grow");
    }
    if (!new AtLeast(1).admits(form.body(REMOVES))) {
      missing.add(REMOVES + ": the sealed members this proposal takes away, or `none`");
    }
    List<Path> tests = PATH.matcher(form.body(CONTRACT)).results().map(MatchResult::group)
        .filter(path -> path.contains("src/test/")).map(root::resolve).filter(Files::isRegularFile).toList();
    if (tests.isEmpty()) {
      missing.add(CONTRACT + ": the path of an existing test under src/test that says what the new members promise");
    }
    String said = tests.stream().map(this::read).collect(Collectors.joining("\n"));
    signatures().stream().filter(signature -> !tests.isEmpty())
        .filter(signature -> !seal.had(signature)).filter(signature -> !new Named(signature).in(said))
        .forEach(signature -> missing.add(CONTRACT + ": no test it lists names `" + signature + "`; a member no test "
            + "asks for is speculation: take it back, or write the test that needs it"));
    return missing;
  }

  /**
   * Whether the proposal says what sealed member it weighed. A module's first design has nothing sealed to weigh: when
   * every module that grows is empty in the seal, `none:` with a reason says so.
   */
  private boolean considered(String said, Seal seal) {
    if (MEMBER.matcher(said).results().map(MatchResult::group).anyMatch(seal::says)) {
      return true;
    }
    return NoneWithReason.exact(NONE_LENGTH).admits(said)
        && growing().stream().allMatch(seal::holdsNothing);
  }

  /** The modules the Grows section names, as cerco wrote them: `- module` lines, the project as the empty name. */
  private List<String> growing() {
    return form.body(GROWS).lines().filter(line -> line.startsWith("- ")).map(line -> line.substring(2).strip())
        .map(module -> module.equals("the project") ? "" : module).toList();
  }

  // A signature already signed, in another module or dropped since, moves: its contract was read when it was signed.

  /** The signatures the Grows section lists, as cerco wrote them: `  - `signature`` lines. */
  private List<String> signatures() {
    return form.body(GROWS).lines().map(String::strip).filter(line -> line.startsWith("- `") && line.endsWith("`"))
        .map(line -> line.substring(3, line.length() - 1)).toList();
  }

  private String read(Path path) {
    return new TextFile(path, path.toString()).text();
  }
}
