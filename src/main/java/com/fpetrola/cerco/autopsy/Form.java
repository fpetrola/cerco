package com.fpetrola.cerco.autopsy;

import com.fpetrola.cerco.form.MarkdownForm;

/**
 * An autopsy as markdown: a title, then sections under "## " headings. What sits inside HTML comments is the
 * template's guidance and counts as nothing, so a form left as it was given is empty.
 */
public final class Form {
  public static final String SYMPTOM = "Symptom";
  public static final String CAUSE = "Cause";
  public static final String CONTEXT = "Context";
  public static final String ELSEWHERE = "Same cause elsewhere";
  public static final String PRINCIPLE = "Principle";
  public static final String CANDIDATE = "Candidate rule";
  public static final String MODEL = "model:";

  private final MarkdownForm form;

  private Form(MarkdownForm form) {
    this.form = form;
  }

  public static Form parse(String text) {
    return new Form(MarkdownForm.parse(text));
  }

  public String title() {
    return form.title();
  }

  /** What the autopsy proposes, as the first line under the candidate rule says it. */
  public Candidate candidate() {
    return Candidate.parse(section(CANDIDATE).lines().findFirst().orElse("").strip());
  }

  /** The missing model the cause names on its `model:` line; empty when it names none. */
  public String model() {
    return section(CAUSE).lines().map(String::strip).filter(line -> line.startsWith(MODEL)).findFirst()
        .map(line -> line.substring(MODEL.length()).strip()).orElse("");
  }

  /** The rule whose findings went away, as the title says it: `Autopsy <id> (<rule>)`. */
  public String ruleId() {
    String title = title();
    int open = title.lastIndexOf('(');
    int close = title.lastIndexOf(')');
    return open >= 0 && close > open ? title.substring(open + 1, close) : "";
  }

  /** Whether it says no rule could catch this, which only a person can accept. */
  public boolean declines() {
    return candidate().declines();
  }

  /** What was written under a heading, guidance left out; empty when the heading is missing. */
  public String section(String heading) {
    return form.body(heading);
  }
}
