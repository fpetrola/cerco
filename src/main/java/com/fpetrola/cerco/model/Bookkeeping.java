package com.fpetrola.cerco.model;

/** How a rule's baseline is kept, told by the rule: it picks its own kind of ledger from the shelf. */
public interface Bookkeeping {

  Ledger ledgerIn(LedgerShelf shelf, String rule);
}
