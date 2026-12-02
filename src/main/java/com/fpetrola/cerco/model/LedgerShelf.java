package com.fpetrola.cerco.model;

/** Where each kind of ledger is kept: the baseline offers one of each, and a rule's bookkeeping picks its own. */
public interface LedgerShelf {

  /** The findings of a rule counted by key; a finding that narrows a frozen one stays frozen in its place. */
  Ledger counted(String rule, Narrowing narrowing);

  /** A ceiling per thing a rule measured over its default ceiling. */
  Ledger ceilinged(String rule, int ceiling);

  /** Nothing frozen: the rule's findings await a person's signature. */
  Ledger signed();
}
