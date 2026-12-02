package com.fpetrola.cerco.rules;

import com.fpetrola.cerco.model.Finding;
import java.util.List;
import java.util.stream.Collectors;

/**
 * What a rule knows about the models its smell usually hides, so that a finding points at the design and not only at
 * the construct: the hypotheses, each with the question that tells it apart, and the known disguises of the same smell
 * that satisfy the rule by the letter.
 */
public record Diagnosis(List<Hypothesis> hypotheses, String notAFix) {

  public Diagnosis {
    hypotheses = List.copyOf(hypotheses);
  }

  public Diagnosis(String notAFix, Hypothesis... hypotheses) {
    this(List.of(hypotheses), notAFix);
  }

  public boolean says() {
    return !hypotheses.isEmpty();
  }

  /** Each model it suspects, one per line, after this prefix. */
  public String suspects(String prefix) {
    return hypotheses.stream().map(hypothesis -> prefix + hypothesis.line() + "\n").collect(Collectors.joining());
  }

  /** A finding nobody read yet, of a rule that suspects one model only, reads as that model. */
  public Finding settle(Finding finding) {
    boolean onlyOne = hypotheses.size() == 1 && finding.reading().isEmpty();
    return onlyOne ? finding.read(hypotheses.get(0).itself()) : finding;
  }
}
