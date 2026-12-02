package com.fpetrola.cerco.model;

/** A rule whose way out is a person's signature, not a baseline: nothing of it is frozen or exempted. */
public record SignedOnly() implements Bookkeeping {

  @Override
  public Ledger ledgerIn(LedgerShelf shelf, String rule) {
    return shelf.signed();
  }
}
