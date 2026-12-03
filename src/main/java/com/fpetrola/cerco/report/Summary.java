package com.fpetrola.cerco.report;

import com.fpetrola.cerco.engine.Outcome;
import com.fpetrola.cerco.model.Finding;
import java.util.ArrayList;
import java.util.List;
import java.util.TreeSet;

/**
 * The one line a person sees of a run: what is red, counted, and where the whole report is. No time taken in it, so
 * two equal runs say the same line; at most a few rules named, so it stays one line.
 */
public record Summary(Outcome outcome, String where) {
  private static final int RULES_NAMED = 4;

  public String line() {
    if (outcome.green()) {
      return "cerco GREEN in " + outcome.label();
    }
    return "cerco RED in " + outcome.label() + ": " + String.join(", ", counts()) + " — full report in " + where;
  }

  /** The parts that are not zero, in the order the report says them. */
  private List<String> counts() {
    List<String> counts = new ArrayList<>();
    List<Finding> fresh = outcome.fresh();
    if (!fresh.isEmpty()) {
      long files = fresh.stream().map(Finding::file).distinct().count();
      counts.add(fresh.size() + " new finding(s) in " + files + " file(s) (" + rules() + ")");
    }
    if (!outcome.owed().isEmpty()) {
      counts.add(outcome.owed().size() + " autopsy(ies) owed");
    }
    if (!outcome.problems().isEmpty()) {
      counts.add(outcome.problems().size() + " problem(s)");
    }
    return counts;
  }

  /** The rules of the new findings by id, the first few named and the rest counted. */
  private String rules() {
    List<String> ids = List.copyOf(new TreeSet<>(outcome.fresh().stream().map(Finding::rule).toList()));
    String named = String.join(", ", ids.subList(0, Math.min(RULES_NAMED, ids.size())));
    return ids.size() > RULES_NAMED ? named + ", +" + (ids.size() - RULES_NAMED) + " more" : named;
  }
}
