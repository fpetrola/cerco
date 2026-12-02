package com.fpetrola.cerco.model;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

/** The key of a finding: built in one place, read back the same, whatever shape the rule gave it. */
class KeyTest {

  @Test
  void aFileAloneIsItsOwnKey() {
    Key key = Key.of("src/main/java/p/Broken.java");
    assertEquals("src/main/java/p/Broken.java", key.text());
    assertEquals("src/main/java/p/Broken.java", key.file());
  }

  @Test
  void theSpotsFollowTheFileSeparatedByBars() {
    assertEquals("src/main/java/p/A.java|parse", Key.of("src/main/java/p/A.java", "parse").text());
    assertEquals("src/main/java/a/A.java|cycle:a,b", Key.of("src/main/java/a/A.java", "cycle:a,b").text());
    assertEquals("src/main/java/p/F0.java|p.Deck.a()|Kind|TAPE",
        Key.of("src/main/java/p/F0.java", "p.Deck.a()", "Kind", "TAPE").text());
    assertEquals("src/main/java/com/x/Engine.java|file", Key.of("src/main/java/com/x/Engine.java", "file").text());
  }

  @Test
  void aKeyReadBackFromTextIsTheSameKey() {
    String text = "src/main/java/p/A.java|p.A.f()|pane.getAllFrames()|Machine";
    Key key = Key.parse(text);
    assertEquals(text, key.text());
    assertEquals(Key.of("src/main/java/p/A.java", "p.A.f()", "pane.getAllFrames()", "Machine"), key);
  }

  @Test
  void fileAndSpotSplitAtTheFirstBar() {
    Key key = Key.parse("src/main/java/p/F0.java|p.Deck.a()|Kind|TAPE");
    assertEquals("src/main/java/p/F0.java", key.file());
    assertEquals("p.Deck.a()|Kind|TAPE", key.spot());
  }

  @Test
  void aKeyWithNoSpotHasTheWholeTextAsSpot() {
    assertEquals("k2", Key.parse("k2").spot());
  }

  @Test
  void aFindingNamedByAKeySitsInTheFileOfTheKey() {
    Key key = Key.of("src/main/java/p/A.java", "parse");
    assertEquals(new Finding("parseable", "src/main/java/p/A.java", 1, key, "broken"), key.finding("parseable", 1,
        "broken"));
  }

  @Test
  void thePlaceIsWhereTheCodeSitsWithinItsSourceRoot() {
    assertEquals("p/A.java|file", Key.parse("mod-a/src/main/java/p/A.java|file").place());
    assertEquals("lib/A.java|file", Key.parse("lib/A.java|file").place());
  }
}
