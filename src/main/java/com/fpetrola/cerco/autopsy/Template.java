package com.fpetrola.cerco.autopsy;

import com.fpetrola.cerco.form.Section;
import com.fpetrola.cerco.model.MissingModel;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/** The form an autopsy starts as: its sections, each with guidance inside a comment that counts as nothing. */
final class Template {

  String text(String id, String ruleId) {
    String sections = Stream.of(
        new Section(Form.SYMPTOM, ""),
        new Section(Form.CAUSE, "<!-- Not what the rule says, but why the code was written that way: the concept, "
            + "responsibility or\nabstraction that was missing or in the wrong place. In your own words, not copied "
            + "from another autopsy.\nThen, on a line of its own, `" + Form.MODEL + " <id>` with the one that fits "
            + "best of:\n" + models() + "-->"),
        new Section(Form.CONTEXT, "<!-- At least two places you read, path:line, one of them outside the fixed "
            + "file(s): callers, the\nhierarchy, the data that flows in, the code that forced the shape. Say what each "
            + "one showed. -->"),
        new Section(Form.ELSEWHERE, "<!-- Other places (path:line) where the same missing model shows, even under a "
            + "different rule or no rule\nat all; they are the next fixes. Or `none` and how you looked. -->"),
        new Section(Form.PRINCIPLE, "<!-- The design principle at stake: tell don't ask, command-query separation, "
            + "single owner of a concept,\npolymorphism over type tests, information hiding... -->"),
        new Section(Form.CANDIDATE, "<!-- One of:\n"
            + "rule: <new-rule-id>  then what it would detect, what it would tell the agent, and an example path:line\n"
            + "none: why no deterministic check could catch this cause; a person files it with mvn cerco:approve, and\n"
            + "      while one waits every other autopsy proposes a rule\n"
            + "covered-by: <id of a rule this cerco has>  when that rule had marked this code and what it told "
            + "already\n      led to the missing model: say why, in " + Candidate.COVERED_LENGTH + " characters or "
            + "more. Not the way out when the rule\n      found the symptom and something else was the cause\n"
            + "same-as: <id of a filed autopsy>  when one already proposed the rule; the sections above still "
            + "describe\nthis case -->"))
        .map(Section::render).collect(Collectors.joining());
    // The file ends with one newline, not with the blank line that separates a section from the next.
    return "# Autopsy " + id + " (" + ruleId + ")\n\n"
        + "<!-- Findings went away. That is the symptom gone, not the cause understood. Read the code around the fix\n"
        + "and answer: what was missing from the model that let this shape appear, where else it shows, and what\n"
        + "rule would stop it next time. cerco stays red until every section is filled; then it files this form in\n"
        + ".cerco/autopsies/ by itself. Places are written path:line, relative to the project root, and must exist. -->\n\n"
        + sections.substring(0, sections.length() - 1);
  }

  private String models() {
    StringBuilder out = new StringBuilder();
    for (MissingModel model : MissingModel.values()) {
      out.append("  ").append(model.id()).append(": ").append(model.absent()).append('\n');
    }
    return out.toString();
  }
}
