package com.fpetrola.cerco.model;

/** A rule that measures sizes: its baseline keeps a ceiling for what it froze over the default one. */
public record Ceilinged(int ceiling) implements Bookkeeping {

  @Override
  public Ledger ledgerIn(LedgerShelf shelf, String rule) {
    return shelf.ceilinged(rule, ceiling);
  }
}
