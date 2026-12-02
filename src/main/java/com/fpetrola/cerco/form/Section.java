package com.fpetrola.cerco.form;

/** One section of a markdown form as cerco writes it: its heading, a blank line, and what goes under it. */
public record Section(String heading, String body) {

  /** The same section, with this guidance in a comment instead of a body when nothing is written. */
  public Section guidedBy(String guidance) {
    return body.isBlank() ? new Section(heading, "<!-- " + guidance + " -->") : this;
  }

  /** The heading and its body, each followed by a blank line; only the heading when there is no body. */
  public String render() {
    return "## " + heading + "\n\n" + (body.isEmpty() ? "" : body + "\n\n");
  }
}
