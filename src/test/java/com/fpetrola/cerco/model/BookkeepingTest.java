package com.fpetrola.cerco.model;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.function.BiConsumer;
import org.junit.jupiter.api.Test;

/** Each kind of bookkeeping picks its own ledger from the shelf, for the rule it is asked for. */
class BookkeepingTest {

  @Test
  void eachKindPicksItsOwnLedger() {
    Shelf shelf = new Shelf();
    Narrowing cycles = (frozenSpot, spot) -> true;
    new Counted(cycles).ledgerIn(shelf, "no-package-cycles");
    new Counted(Narrowing.NEVER).ledgerIn(shelf, "no-switch");
    new Ceilinged(400).ledgerIn(shelf, "file-length");
    new SignedOnly().ledgerIn(shelf, "sealed-surface");
    assertEquals(List.of("counted no-package-cycles narrows", "counted no-switch", "ceilinged file-length 400",
        "signed"), shelf.told);
  }

  @Test
  void plainFindingsNeverNarrow() {
    assertEquals(false, Narrowing.NEVER.narrows("cycle:a,b,c", "cycle:a,b"));
  }

  private static final class Shelf implements LedgerShelf {
    private final List<String> told = new ArrayList<>();

    @Override
    public Ledger counted(String rule, Narrowing narrowing) {
      told.add("counted " + rule + (narrowing.narrows("a", "b") ? " narrows" : ""));
      return new Blank();
    }

    @Override
    public Ledger ceilinged(String rule, int ceiling) {
      told.add("ceilinged " + rule + " " + ceiling);
      return new Blank();
    }

    @Override
    public Ledger signed() {
      told.add("signed");
      return new Blank();
    }
  }

  private static final class Blank implements Ledger {

    @Override
    public int freeze(Harvest harvest) {
      return 0;
    }

    @Override
    public Settled reconcile(Harvest harvest, Retention retention, BiConsumer<String, List<String>> solved) {
      return Settled.NOTHING;
    }

    @Override
    public int frozenCount() {
      return 0;
    }

    @Override
    public boolean keeps() {
      return false;
    }

    @Override
    public boolean adopted(Set<String> frozenRules) {
      return true;
    }
  }
}
