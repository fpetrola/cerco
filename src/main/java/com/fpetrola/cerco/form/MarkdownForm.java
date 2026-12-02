package com.fpetrola.cerco.form;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * A form written in markdown: a title, then sections under "## " headings. What sits inside HTML comments is the
 * guidance cerco wrote and counts as nothing, so a form left as it was given is empty. The one place that reads such
 * a form, for the autopsies and for the surface proposal alike.
 */
public final class MarkdownForm {
  private static final String GUIDANCE = "(?s)<!--.*?-->";
  private static final String HEADING = "## ";
  private final String text;
  private final String title;
  private final Map<String, String> sections;

  private MarkdownForm(String text, String title, Map<String, String> sections) {
    this.text = text;
    this.title = title;
    this.sections = sections;
  }

  /**
   * Reads the form: the title is the first "# " line, each section is what follows its heading up to the next one,
   * and what comes before the first heading is the section with no heading. A heading said twice keeps the last.
   */
  public static MarkdownForm parse(String text) {
    String bare = text.replaceAll(GUIDANCE, "");
    String title = bare.lines().filter(line -> line.startsWith("# ")).findFirst().orElse("# ").substring(2).strip();
    Map<String, String> sections = new LinkedHashMap<>();
    String current = "";
    StringBuilder body = new StringBuilder();
    for (String line : bare.split("\n", -1)) {
      if (line.startsWith(HEADING)) {
        sections.put(current, body.toString().strip());
        current = line.substring(HEADING.length()).strip();
        body.setLength(0);
      } else {
        body.append(line).append('\n');
      }
    }
    sections.put(current, body.toString().strip());
    return new MarkdownForm(text, title, sections);
  }

  public String title() {
    return title;
  }

  /** What was written under a heading, guidance left out; empty when the heading is missing. */
  public String body(String heading) {
    return sections.getOrDefault(heading, "");
  }

  /** The form as written with every comment taken out: what a person reads. */
  public String withoutGuidance() {
    return text.replaceAll(GUIDANCE, "");
  }

  /**
   * The form as written with what is under one heading replaced, everything else, comments included, kept byte for
   * byte; the form unchanged when it has no such heading.
   */
  public String with(String heading, String body) {
    String marker = HEADING + heading + "\n";
    int start = text.indexOf(marker);
    if (start < 0) {
      return text;
    }
    int from = start + marker.length();
    int next = text.indexOf("\n" + HEADING, from);
    String rest = next < 0 ? "" : text.substring(next);
    return text.substring(0, from) + "\n" + body + rest;
  }
}
