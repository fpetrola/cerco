package com.fpetrola.cerco.exemptions;

import com.fpetrola.cerco.form.AtLeast;
import com.fpetrola.cerco.form.OneOf;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;

/**
 * What an exemption entry has to say, for a file that knows those rules and those categories: a known rule, a target,
 * a reason long enough to be one, a category, and exactly one limit.
 */
final class EntryCheck {
  private static final int REASON_LENGTH = 20;
  private final Set<String> knownRules;
  private final Set<String> categories;

  EntryCheck(Set<String> knownRules, Set<String> categories) {
    this.knownRules = knownRules;
    this.categories = categories;
  }

  /** What is wrong with the entry as written, in the order a person reads it; empty when nothing is. */
  List<String> problems(ExemptionEntry entry) {
    List<String> wrong = new ArrayList<>();
    if (!new OneOf(knownRules).admits(entry.getRule())) {
      wrong.add("rule '" + entry.getRule() + "' is not one of " + knownRules.stream().sorted().toList());
    }
    if (!new AtLeast(1).admits(entry.getTarget())) {
      wrong.add("target is empty; it is a glob over paths relative to the project root");
    }
    if (!new AtLeast(REASON_LENGTH).admits(entry.getReason())) {
      wrong.add("reason must say why in at least " + REASON_LENGTH + " characters");
    }
    if (!new OneOf(categories).admits(entry.getCategory())) {
      wrong.add("category must be one of " + categories.stream().sorted().toList());
    }
    wrong.addAll(dateProblem(entry).stream().toList());
    if (limits(entry).size() != 1) {
      wrong.add("exactly one limit is required: until (a date), untilVersion, or budget (a count)");
    }
    return wrong;
  }

  /** The one limit the entry sets; empty when it sets none, or several, or a date that is not one. */
  Optional<Limit> limit(ExemptionEntry entry) {
    List<Limit> limits = limits(entry);
    return limits.size() == 1 ? Optional.of(limits.get(0)) : Optional.empty();
  }

  private List<Limit> limits(ExemptionEntry entry) {
    List<Limit> limits = new ArrayList<>();
    if (!entry.getUntil().isBlank()) {
      date(entry).ifPresent(date -> limits.add(new Limit.Until(date)));
    }
    if (!entry.getUntilVersion().isBlank()) {
      limits.add(new Limit.UntilVersion(entry.getUntilVersion().strip()));
    }
    Optional.ofNullable(entry.getBudget()).ifPresent(count -> limits.add(new Limit.Budget(count)));
    return limits;
  }

  /** The date `until` says, when it says one; it is not blank here. */
  private Optional<LocalDate> date(ExemptionEntry entry) {
    return dateProblem(entry).isEmpty() ? Optional.of(LocalDate.parse(entry.getUntil().strip())) : Optional.empty();
  }

  /** What is wrong with `until`, when it is written and is not a date. */
  private Optional<String> dateProblem(ExemptionEntry entry) {
    try {
      if (!entry.getUntil().isBlank()) {
        LocalDate.parse(entry.getUntil().strip());
      }
      return Optional.empty();
    } catch (DateTimeParseException e) {
      return Optional.of("until must be a date like 2027-03-31, not '" + entry.getUntil() + "' (" + e.getMessage()
          + ")");
    }
  }
}
