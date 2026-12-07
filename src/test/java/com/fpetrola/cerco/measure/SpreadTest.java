package com.fpetrola.cerco.measure;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;

class SpreadTest {

  @Test
  void percentilesByNearestRank() {
    Spread spread = Spread.of(IntStream.rangeClosed(1, 100).map(i -> 101 - i).boxed().toList());
    assertEquals(new Spread(50, 90, 95, 99, 100), spread);
    assertEquals("50/90/95/99/100", spread.said());
    assertEquals("95/99/100", spread.tail());
  }

  @Test
  void nothingMeasuredSpreadsAsZeros() {
    assertEquals(new Spread(0, 0, 0, 0, 0), Spread.of(List.of()));
  }

  @Test
  void oneValueIsEveryPercentile() {
    assertEquals(new Spread(7, 7, 7, 7, 7), Spread.of(List.of(7)));
  }

  @Test
  void aShortSeriesTakesItsTailForTheHighPercentiles() {
    assertEquals(new Spread(2, 4, 4, 4, 4), Spread.of(List.of(4, 1, 3, 2)));
  }
}
