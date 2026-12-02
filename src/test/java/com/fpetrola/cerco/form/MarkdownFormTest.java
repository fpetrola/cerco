package com.fpetrola.cerco.form;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class MarkdownFormTest {
  private static final String TEXT = "# Autopsy a (no-cast)\n\n<!-- guidance\nover lines -->\n\n## Symptom\n\nold\n\n"
      + "## Cause\n\n<!-- say it -->\nthe cause\n  \n## Cause\n\nsaid twice\n";

  @Test
  void readsTheTitleAndEachSectionWithoutGuidance() {
    MarkdownForm form = MarkdownForm.parse(TEXT);
    assertEquals("Autopsy a (no-cast)", form.title());
    assertEquals("old", form.body("Symptom"));
    assertEquals("said twice", form.body("Cause"));
    assertEquals("", form.body("Missing"));
  }

  @Test
  void whatComesBeforeTheFirstHeadingIsTheUntitledSection() {
    assertEquals("# Autopsy a (no-cast)", MarkdownForm.parse(TEXT).body(""));
  }

  @Test
  void aFormWithoutTitleHasAnEmptyOne() {
    assertEquals("", MarkdownForm.parse("## Need\n\nx").title());
    assertEquals("", MarkdownForm.parse("## Need").body("Need"));
  }

  @Test
  void withoutGuidanceTakesOutEveryComment() {
    assertEquals("a\n\nb", MarkdownForm.parse("a<!-- x\ny -->\n\nb<!---->").withoutGuidance());
  }

  @Test
  void replacingASectionKeepsEverythingElseAsWritten() {
    assertEquals("# T\n\n<!-- kept -->\n\n## Symptom\n\nnew\n\n## Cause\n\n<!-- kept -->\n",
        MarkdownForm.parse("# T\n\n<!-- kept -->\n\n## Symptom\n\nold\n\n## Cause\n\n<!-- kept -->\n")
            .with("Symptom", "new\n"));
    assertEquals("# T\n## Symptom\n\nnew\n", MarkdownForm.parse("# T\n## Symptom\nold\n").with("Symptom", "new\n"));
    assertEquals("# T\n", MarkdownForm.parse("# T\n").with("Symptom", "new\n"));
  }

  @Test
  void aSectionRendersUnderItsHeadingAndGuidanceStandsInForAnEmptyBody() {
    assertEquals("## Need\n\nbody\n\n", new Section("Need", "body").render());
    assertEquals("## Symptom\n\n", new Section("Symptom", "").render());
    assertEquals("## Need\n\n<!-- say it -->\n\n", new Section("Need", " \n").guidedBy("say it").render());
    assertEquals("## Need\n\nwritten\n\n", new Section("Need", "written").guidedBy("say it").render());
  }
}
