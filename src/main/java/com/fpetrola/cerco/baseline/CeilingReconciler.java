package com.fpetrola.cerco.baseline;

import com.fpetrola.cerco.model.Finding;
import com.fpetrola.cerco.model.Key;
import com.fpetrola.cerco.model.Measure;
import com.fpetrola.cerco.model.Settled;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

/**
 * Matches today's measures against frozen ceilings. Above its ceiling, a thing is a fresh finding; below it, the
 * ceiling comes down to meet it; at or under the default, the entry is gone. A ceiling whose file is gone goes with
 * the measure of the same code in the same place of another source root: the file moved, and so does its ceiling.
 */
final class CeilingReconciler {
  private final String rule;
  private final int ceiling;

  CeilingReconciler(String rule, int ceiling) {
    this.rule = rule;
    this.ceiling = ceiling;
  }

  record Outcome(List<Finding> fresh, int solved, int frozen, Map<String, Integer> updated,
      Set<String> carried) {

    Outcome plusSolved(int more) {
      return new Outcome(fresh, solved + more, frozen, updated, carried);
    }

    /** What the run counts of it: the new findings, how many went away, how many stand. */
    Settled settled() {
      return new Settled(fresh, solved, frozen);
    }
  }

  Outcome reconcile(List<Measure> measures, Map<String, Integer> stored, Set<String> scopeFiles,
      Map<String, Integer> departed) {
    Map<String, Integer> updated = new TreeMap<>();
    stored.forEach((key, frozen) -> {
      if (!scopeFiles.contains(Key.parse(key).file())) {
        updated.put(key, frozen);
      }
    });
    List<Finding> fresh = new ArrayList<>();
    Map<String, String> movedFrom = movedFrom(departed, measures, stored);
    for (Measure measure : measures) {
      String from = movedFrom.get(measure.key().text());
      Integer frozen = from == null ? stored.get(measure.key().text()) : departed.get(from);
      int limit = frozen == null ? ceiling : frozen;
      if (measure.value() > limit) {
        fresh.add(measure.over(limit, rule));
      }
      if (frozen != null && measure.value() > ceiling) {
        updated.put(measure.key().text(), Math.min(frozen, measure.value()));
      }
    }
    updated.keySet().removeAll(movedFrom.values());
    List<String> inScope = stored.keySet().stream().filter(key -> scopeFiles.contains(Key.parse(key).file())).toList();
    int kept = (int) inScope.stream().filter(updated::containsKey).count();
    return new Outcome(fresh.stream().sorted().toList(), inScope.size() - kept, kept, updated,
        Set.copyOf(movedFrom.values()));
  }

  /** each measure with no ceiling of its own -> the departed ceiling of the same place it inherits. */
  private static Map<String, String> movedFrom(Map<String, Integer> departed, List<Measure> measures,
      Map<String, Integer> stored) {
    Map<String, String> byPlace = new TreeMap<>();
    departed.keySet().forEach(key -> byPlace.put(Key.parse(key).place(), key));
    Map<String, String> movedFrom = new TreeMap<>();
    for (Measure measure : measures) {
      String from = stored.containsKey(measure.key().text()) ? null : byPlace.remove(measure.key().place());
      if (from != null)
        movedFrom.put(measure.key().text(), from);
    }
    return movedFrom;
  }

  /** The ceilings to freeze on day one: every measure above the default, at its current value. */
  Map<String, Integer> freeze(List<Measure> measures) {
    Map<String, Integer> ceilings = new TreeMap<>();
    for (Measure measure : measures) {
      if (measure.value() > ceiling) {
        ceilings.put(measure.key().text(), measure.value());
      }
    }
    return ceilings;
  }
}
