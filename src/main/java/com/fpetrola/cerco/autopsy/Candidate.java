package com.fpetrola.cerco.autopsy;

import com.fpetrola.cerco.form.AtLeast;
import com.fpetrola.cerco.form.PlacesExist;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Stream;

/**
 * What an autopsy answers under its candidate rule, as its first line says it: a new rule (`rule:`), a rule this
 * cerco has that was enough (`covered-by:`), no rule at all (`none:`), or the rule another autopsy asked for
 * (`same-as:`). The one place that reads those sayings; each answer knows what it still has to say.
 */
public sealed interface Candidate {
  int REASON_LENGTH = 100;
  int COVERED_LENGTH = 150;

  /** The candidate the first line of the section states; {@link Unstated} when it starts with none of the sayings. */
  static Candidate parse(String line) {
    return Stream.<Function<String, Optional<Candidate>>>of(
            said -> named("rule:", said).map(Proposed::new),
            said -> named("covered-by:", said).map(CoveredBy::new),
            said -> after("none:", said).map(None::new),
            said -> named("same-as:", said).map(SameAs::new))
        .flatMap(reader -> reader.apply(line).stream()).findFirst().orElseGet(Unstated::new);
  }

  /** What the section still has to say for this candidate, given everything written under it. */
  List<String> check(Solved solved, String text, Evidence evidence);

  /** The rule this candidate asks for, following an autopsy named to the rule it asks for; empty when none. */
  default String proposes(Function<String, Optional<String>> following) {
    return "";
  }

  /** Whether it says no rule could catch the cause, which only a person can accept. */
  default boolean declines() {
    return false;
  }

  /** What the line says after the saying, when it starts with it. */
  private static Optional<String> after(String saying, String line) {
    return Optional.of(line).filter(said -> said.startsWith(saying))
        .map(said -> said.substring(saying.length()).strip());
  }

  /** The id named right after the saying, when the line starts with it. */
  private static Optional<String> named(String saying, String line) {
    return after(saying, line).map(rest -> rest.split(" ")[0]);
  }

  /** `rule: <id>`: a rule this cerco does not have yet, what it would detect, and an example of it. */
  record Proposed(String ruleId) implements Candidate {

    /** A rule this cerco already gates with is no proposal: it found the symptom, or it could have and did not. */
    @Override
    public List<String> check(Solved solved, String text, Evidence evidence) {
      if (ruleId.equals(solved.ruleId())) {
        return List.of(Form.CANDIDATE + ": `" + ruleId + "` already exists and is the rule that found the symptom; "
            + "propose the rule that would have caught the cause, or say why this one is enough with `covered-by: "
            + ruleId + "`");
      }
      if (evidence.gates(ruleId)) {
        return List.of(Form.CANDIDATE + ": `" + ruleId + "` is a rule this cerco already has; propose a new one, or "
            + "say with `covered-by: " + ruleId + "` why what it told was enough");
      }
      List<String> missing = new ArrayList<>(new AtLeast(REASON_LENGTH).problems(text,
          Form.CANDIDATE + ": what the rule would detect and what it would tell"));
      missing.addAll(new PlacesExist(evidence::places, 1).problems(text,
          Form.CANDIDATE + ": an example of what the rule would catch, as path:line"));
      return missing;
    }

    @Override
    public String proposes(Function<String, Optional<String>> following) {
      return ruleId;
    }
  }

  /** `covered-by: <id>`: a rule this cerco has had marked this code, and what it told led to the missing model. */
  record CoveredBy(String ruleId) implements Candidate {

    @Override
    public List<String> check(Solved solved, String text, Evidence evidence) {
      if (!evidence.gates(ruleId)) {
        return List.of(Form.CANDIDATE + ": `covered-by: " + ruleId + "` names no rule this cerco gates with");
      }
      List<String> missing = new ArrayList<>(new AtLeast(COVERED_LENGTH).problems(text, Form.CANDIDATE + ": why "
          + "what `" + ruleId + "` told about this code already led to the model that was missing"));
      if (!evidence.marked(ruleId, solved)) {
        missing.add(Form.CANDIDATE + ": `" + ruleId + "` neither lost the findings of this autopsy nor has any frozen "
            + "in the file(s) that were fixed, so it did not mark this code; name the rule that did, or propose one");
      }
      return missing;
    }
  }

  /** `none:`: no deterministic rule could catch the cause; it waits for a person. */
  record None(String reason) implements Candidate {

    @Override
    public List<String> check(Solved solved, String text, Evidence evidence) {
      return new AtLeast(REASON_LENGTH).problems(text, Form.CANDIDATE + ": why no deterministic rule could catch this");
    }

    @Override
    public boolean declines() {
      return true;
    }
  }

  /** `same-as: <autopsy id>`: a filed autopsy already asked for the rule this one would. */
  record SameAs(String autopsyId) implements Candidate {

    @Override
    public List<String> check(Solved solved, String text, Evidence evidence) {
      if (!evidence.filed(autopsyId)) {
        return List.of(Form.CANDIDATE + ": `same-as: " + autopsyId + "` names no filed autopsy");
      }
      return evidence.proposes(autopsyId).isEmpty() ? List.of(Form.CANDIDATE + ": `same-as: " + autopsyId + "` names "
          + "an autopsy that proposes no rule; `same-as:` joins a rule already asked for, so name one that asks for a "
          + "rule, or propose one with `rule:`") : List.of();
    }

    @Override
    public String proposes(Function<String, Optional<String>> following) {
      return autopsyId.isEmpty() ? "" : following.apply(autopsyId).orElse("");
    }
  }

  /** A first line that starts with none of the sayings: the section has yet to say which candidate it is. */
  record Unstated() implements Candidate {

    @Override
    public List<String> check(Solved solved, String text, Evidence evidence) {
      return List.of(Form.CANDIDATE + ": start with `rule: <new-rule-id>` and describe what it would detect with an "
          + "example (path:line), or `same-as: <autopsy id>` when an autopsy already filed proposed the rule, or "
          + "`covered-by: <rule id>` when a rule this cerco has already led to the missing model, or `none:` and why "
          + "no rule could catch this, which waits until a person accepts it");
    }
  }
}
