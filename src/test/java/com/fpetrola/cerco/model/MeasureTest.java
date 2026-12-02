package com.fpetrola.cerco.model;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Optional;
import org.junit.jupiter.api.Test;

/** A size measured over its ceiling is a finding of the rule that measured it, keyed as the measure is. */
class MeasureTest {

  @Test
  void overItsCeilingAMeasureIsAFindingThatSaysTheCeiling() {
    Measure measure = new Measure(Key.of("a/A.java", "file"), "a/A.java", 1, 420, "420 lines");
    assertEquals(new Finding("file-length", "a/A.java", 1, Key.parse("a/A.java|file"), "420 lines (ceiling 400)",
        Optional.empty()), measure.over(400, "file-length"));
  }

  @Test
  void theFindingKeepsTheReadingOfTheMeasure() {
    Reading reading = new Reading(MissingModel.SHAPE_REPEATED, "because", "then");
    Measure measure = new Measure(Key.of("a/A.java", "file"), "a/A.java", 1, 420, "420 lines").read(reading);
    assertEquals(Optional.of(reading), measure.over(400, "file-length").reading());
  }
}
