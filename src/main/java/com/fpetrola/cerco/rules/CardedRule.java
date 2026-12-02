package com.fpetrola.cerco.rules;

/** A rule that says what it is through the card it was built with, once: every rule of the catalogue. */
public abstract class CardedRule implements Rule {
  private final RuleCard card;

  protected CardedRule(RuleCard card) {
    this.card = card;
  }

  @Override
  public final RuleCard card() {
    return card;
  }
}
