package com.fpetrola.cerco.model;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Optional;
import org.junit.jupiter.api.Test;

/** Where a rule saw something: the file, the line and the member, and the key and finding that place makes. */
class WhereTest {
  private final Where where = new Where("src/main/java/p/A.java", 7, "p.A.f(int)");

  @Test
  void itsKeyIsTheFileTheMemberAndWhatTheRuleRemembers() {
    assertEquals("src/main/java/p/A.java|p.A.f(int)", where.finding("r", "d").key().text());
    assertEquals("src/main/java/p/A.java|p.A.f(int)|Kind|TAPE", where.finding("r", "d", "Kind", "TAPE").key().text());
  }

  @Test
  void itsFindingSitsAtItsFileAndLine() {
    Finding finding = where.finding("no-switch", "switch on a code", "switch(k)");
    assertEquals(new Finding("no-switch", "src/main/java/p/A.java", 7,
        Key.parse("src/main/java/p/A.java|p.A.f(int)|switch(k)"), "switch on a code", Optional.empty()), finding);
  }
}
