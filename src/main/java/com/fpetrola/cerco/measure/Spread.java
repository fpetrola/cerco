package com.fpetrola.cerco.measure;

import java.util.List;
import java.util.Locale;

/**
 * How a measure spreads over many things: its 50th, 90th, 95th and 99th percentile and its maximum, by nearest rank.
 * Nothing measured spreads as zeros.
 */
public record Spread(int p50, int p90, int p95, int p99, int max) {

  /** The spread of the values given, in any order. */
  public static Spread of(List<Integer> values) {
    List<Integer> sorted = values.stream().sorted().toList();
    return new Spread(rank(sorted, 50), rank(sorted, 90), rank(sorted, 95), rank(sorted, 99),
        sorted.isEmpty() ? 0 : sorted.get(sorted.size() - 1));
  }

  private static int rank(List<Integer> sorted, int percent) {
    int at = (int) Math.ceil(percent / 100.0 * sorted.size()) - 1;
    return sorted.isEmpty() ? 0 : sorted.get(Math.max(at, 0));
  }

  /** {@code p50/p90/p95/p99/max}. */
  public String said() {
    return String.format(Locale.ROOT, "%d/%d/%d/%d/%d", p50, p90, p95, p99, max);
  }

  /** {@code p95/p99/max}, for what is only looked at in its tail. */
  public String tail() {
    return String.format(Locale.ROOT, "%d/%d/%d", p95, p99, max);
  }
}
