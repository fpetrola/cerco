package com.fpetrola.cerco.report;

import com.fpetrola.cerco.engine.Outcome;
import com.fpetrola.cerco.engine.Waiting;
import com.fpetrola.cerco.model.Finding;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * The one line a person sees of a run: what is red and where the whole report is. First what only that person can
 * clear, then the new findings, named when they are one or two and counted by rule when more, then what else is owed.
 * No time taken in it, so two equal runs say the same line; never longer than {@link #LIMIT}, so it stays one line.
 */
public record Summary(Outcome outcome, String where) {
  /**
   * The most a line says, in chars. Past it the parts are cut with an ellipsis and where the report is stays; when the
   * head and where alone pass it, the head is cut instead, and the place too when it alone does. A cut never splits a
   * surrogate pair.
   */
  public static final int LIMIT = 300;
  private static final int NAMED = 2;
  private static final int RULES_NAMED = 4;

  public String line() {
    if (outcome.green()) {
      return fitted("cerco GREEN in " + outcome.label(), "", "");
    }
    return fitted("cerco RED in " + outcome.label() + ": ", String.join("; ", parts()), " — details in " + where);
  }

  /** The three as one line no longer than the limit: the parts cut first, then the head, then everything. */
  private static String fitted(String head, String parts, String tail) {
    if (head.length() + parts.length() + tail.length() <= LIMIT) {
      return head + parts + tail;
    }
    int room = LIMIT - head.length() - tail.length();
    if (room >= 1) {
      return head + prefix(parts, room - 1) + "…" + tail;
    }
    int headRoom = LIMIT - tail.length() - 1;
    if (headRoom >= 0) {
      return prefix(head, headRoom) + "…" + tail;
    }
    return prefix(head + tail, LIMIT - 1) + "…";
  }

  /** At most this many chars from the start, one less if the last would split a surrogate pair. */
  private static String prefix(String text, int length) {
    int end = Math.min(length, text.length());
    if (end > 0 && Character.isHighSurrogate(text.charAt(end - 1))) {
      end--;
    }
    return text.substring(0, end);
  }

  /** The parts that are not zero: what waits for a person, the findings, the autopsies, the other problems. */
  private List<String> parts() {
    List<String> parts = new ArrayList<>();
    List<Waiting> forPerson = outcome.forPerson();
    if (!forPerson.isEmpty()) {
      List<String> edited = outcome.editedFirst();
      String first = edited.isEmpty() ? "" : "edit " + String.join(", ", edited) + ", then ";
      parts.add("waits for you: " + first + "`mvn cerco:approve` (" + String.join(", ",
          new LinkedHashSet<>(forPerson.stream().map(Waiting::what).toList())) + ")");
    }
    if (!outcome.fresh().isEmpty()) {
      parts.add(findings(outcome.fresh()));
    }
    if (!outcome.owed().isEmpty()) {
      parts.add(outcome.owed().size() + " autopsy(ies) owed");
    }
    int others = outcome.otherProblems().size();
    if (others > 0) {
      parts.add(others + (forPerson.isEmpty() ? " problem(s)" : " other problem(s)"));
    }
    return parts;
  }

  /** One or two findings by rule, file name and line; more, counted, with how many of each rule. */
  private static String findings(List<Finding> fresh) {
    if (fresh.size() <= NAMED) {
      return String.join(", ", fresh.stream().map(Summary::named).toList());
    }
    long files = fresh.stream().map(Finding::file).distinct().count();
    return fresh.size() + " new finding(s) in " + files + " file(s) (" + perRule(fresh) + ")";
  }

  private static String named(Finding finding) {
    String file = finding.file();
    return finding.rule() + " " + file.substring(file.lastIndexOf('/') + 1) + ":" + finding.line();
  }

  /** How many findings of each rule, the most first, the first few said and the rest counted. */
  private static String perRule(List<Finding> fresh) {
    Map<String, Integer> counts = new TreeMap<>();
    fresh.forEach(finding -> counts.merge(finding.rule(), 1, Integer::sum));
    List<String> said = counts.entrySet().stream()
        .sorted(Map.Entry.<String, Integer>comparingByValue(Comparator.reverseOrder())
            .thenComparing(Map.Entry.comparingByKey()))
        .map(count -> count.getValue() + " " + count.getKey()).toList();
    String named = String.join(", ", said.subList(0, Math.min(RULES_NAMED, said.size())));
    return said.size() > RULES_NAMED ? named + ", +" + (said.size() - RULES_NAMED) + " more" : named;
  }
}
