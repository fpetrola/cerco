package com.fpetrola.cerco.hooks;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.charset.StandardCharsets;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;

class ExcerptTest {
  private static final String SUMMARY = "cerco RED in quick: 400 new finding(s) — full report in target/cerco/quick.txt";
  private static final Pattern FOOTER = Pattern.compile(
      "\\[cerco cut the report here: (\\d+) of (\\d+) characters shown\\] (.*)");

  @Test
  void aReportThatFitsGoesWhole() {
    String report = "cerco RED in quick\n  A.java:1 too long\n";
    assertEquals(report, new Excerpt(report, SUMMARY, Excerpt.LIMIT).text());
  }

  @Test
  void aLongReportIsCutAtALineEndWithAFooterThatEndsInTheSummary() {
    String report = IntStream.range(0, 400).mapToObj(i -> String.format("line %03d: %s", i, "x".repeat(39)))
        .collect(Collectors.joining("\n", "", "\n"));
    assertEquals(20_000, report.length());
    String text = new Excerpt(report, SUMMARY, Excerpt.LIMIT).text();
    assertTrue(text.length() <= Excerpt.LIMIT, () -> "length " + text.length());
    int footerAt = text.lastIndexOf('\n') + 1;
    String shown = text.substring(0, footerAt);
    assertTrue(report.startsWith(shown));
    assertTrue(shown.endsWith("x\n"));
    Matcher footer = FOOTER.matcher(text.substring(footerAt));
    assertTrue(footer.matches(), text.substring(footerAt));
    assertEquals(shown.length(), Integer.parseInt(footer.group(1)));
    assertEquals(20_000, Integer.parseInt(footer.group(2)));
    assertEquals(SUMMARY, footer.group(3));
    assertTrue(text.endsWith(SUMMARY));
  }

  @Test
  void aSingleGiantLineIsCutHard() {
    String report = "y".repeat(20_000);
    String text = new Excerpt(report, SUMMARY, Excerpt.LIMIT).text();
    assertTrue(text.length() <= Excerpt.LIMIT, () -> "length " + text.length());
    int footerAt = text.lastIndexOf('\n');
    Matcher footer = FOOTER.matcher(text.substring(footerAt + 1));
    assertTrue(footer.matches());
    assertEquals("y".repeat(footerAt), text.substring(0, footerAt));
    assertEquals(footerAt, Integer.parseInt(footer.group(1)));
  }

  @Test
  void aHardCutNeverSplitsACharacterOutsideTheBasicPlane() {
    for (String report : new String[] {"\uD83D\uDE00".repeat(10_000), "y" + "\uD83D\uDE00".repeat(10_000)}) {
      String text = new Excerpt(report, SUMMARY, Excerpt.LIMIT).text();
      assertTrue(text.length() <= Excerpt.LIMIT, () -> "length " + text.length());
      assertEquals(text, new String(text.getBytes(StandardCharsets.UTF_8), StandardCharsets.UTF_8));
      String shown = text.substring(0, text.lastIndexOf('\n'));
      assertTrue(report.startsWith(shown));
      Matcher footer = FOOTER.matcher(text.substring(shown.length() + 1));
      assertTrue(footer.matches());
      assertEquals(shown.length(), Integer.parseInt(footer.group(1)));
    }
  }

  @Test
  void aSummaryLongerThanTheLimitStillKeepsTheTextWithinIt() {
    String text = new Excerpt("z".repeat(500), "s".repeat(300), 100).text();
    assertTrue(text.length() <= 100, () -> "length " + text.length());
  }
}
