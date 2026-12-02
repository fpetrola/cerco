package com.fpetrola.cerco.model;

/** A rule whose baseline counts its findings by key, the way most rules are kept. */
public record Counted(Narrowing narrowing) implements Bookkeeping {

  @Override
  public Ledger ledgerIn(LedgerShelf shelf, String rule) {
    return shelf.counted(rule, narrowing);
  }
}
