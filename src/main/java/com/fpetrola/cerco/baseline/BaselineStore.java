package com.fpetrola.cerco.baseline;

import com.fpetrola.cerco.io.Attempt;
import com.fpetrola.cerco.io.TextFile;
import com.fpetrola.cerco.model.Frozen;
import com.fpetrola.cerco.model.Ledger;
import com.fpetrola.cerco.model.LedgerShelf;
import com.fpetrola.cerco.model.Narrowing;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.function.BiConsumer;
import java.util.stream.Stream;

/**
 * The frozen state of the project on the day the gate arrived, one text file per rule under .cerco/baseline, written
 * to be read in a diff: a number, a tab, the key. The store only ever loses entries. It keeps a ledger of each kind,
 * and each ledger owns its rule's file.
 */
public final class BaselineStore implements LedgerShelf, Frozen {
  /**
   * What cerco records of its own runs (the digest of each file, of the project and of itself): a git conflict in them
   * has nothing for a person to decide, and is resolved to the committed side.
   */
  private static final java.util.Set<String> RECORDS = java.util.Set.of(DigestBook.DIGESTS, DigestBook.SELF);
  private final Path dir;

  public BaselineStore(Path dir) {
    this.dir = dir;
  }

  public Path dir() {
    return dir;
  }

  public boolean exists() {
    return Files.exists(dir.resolve("frozen"));
  }

  public Optional<String> frozenOn() {
    return exists() ? Optional.of(frozenLines().get(0)) : Optional.empty();
  }

  /** The rules the freeze covered. A rule missing here arrived after the freeze and has no baseline yet. */
  public Set<String> frozenRules() {
    return exists() ? new TreeSet<>(frozenLines().subList(1, frozenLines().size())) : Set.of();
  }

  public void markFrozen(LocalDate today, Collection<String> ruleIds) {
    StringBuilder out = new StringBuilder(today.toString()).append('\n');
    new TreeSet<>(ruleIds).forEach(id -> out.append(id).append('\n'));
    write(dir.resolve("frozen"), out.toString());
  }

  /** Adds rules to the freeze, keeping its date: how a rule that arrived later gets its baseline. */
  public void extendFrozen(Collection<String> ruleIds) {
    Set<String> all = new TreeSet<>(frozenRules());
    all.addAll(ruleIds);
    markFrozen(LocalDate.parse(frozenLines().get(0)), all);
  }

  /** Takes rules out of the freeze and drops their baselines: only for a person accepting that a rule is gone. */
  public void unfreeze(Collection<String> ruleIds) {
    Set<String> kept = new TreeSet<>(frozenRules());
    kept.removeAll(ruleIds);
    ruleIds.forEach(id -> {
      counted(id, Narrowing.NEVER).write(new Multiset());
      ceilinged(id, 0).write(Map.of());
    });
    markFrozen(LocalDate.parse(frozenLines().get(0)), kept);
  }

  private List<String> frozenLines() {
    return lines("frozen");
  }

  /** A plain list kept beside the baseline, one entry per line. */
  public List<String> lines(String name) {
    Path file = dir.resolve(name);
    return Files.exists(file) ? Stream.of(read(file).split("\n")).map(String::strip).filter(line -> !line.isEmpty())
        .toList() : List.of();
  }

  /** Writes a plain list beside the baseline; an empty one removes its file. */
  public void writeLines(String name, Collection<String> lines) {
    writeOrRemove(dir.resolve(name), String.join("\n", lines) + "\n", lines.isEmpty());
  }

  @Override
  public CountedLedger counted(String rule, Narrowing narrowing) {
    return new CountedLedger(this, rule, narrowing);
  }

  @Override
  public CeilingLedger ceilinged(String rule, int ceiling) {
    return new CeilingLedger(this, rule, ceiling);
  }

  @Override
  public Ledger signed() {
    return new SignatureLedger();
  }

  /** The keys of a rule counted by key, as its file holds them: what a rule may ask of what it froze. */
  @Override
  public Set<String> keysOf(String rule) {
    return Set.copyOf(counted(rule, Narrowing.NEVER).frozen().keys());
  }

  /**
   * A rule the freeze never saw joins it now, keeping its date; answers whether it did, so that its ledger freezes
   * its findings as they stand. Only once a baseline exists: before that, nothing is frozen.
   */
  boolean enlists(String rule) {
    if (!exists() || frozenRules().contains(rule)) {
      return false;
    }
    extendFrozen(List.of(rule));
    return true;
  }

  /** Each row of a rule's file: its key and its number, a count or a ceiling. */
  void eachRow(String name, BiConsumer<String, Integer> row) {
    rows(dir.resolve(name)).forEach(fields -> row.accept(fields[1], Integer.parseInt(fields[0])));
  }

  /** Writes a rule's file, a number and a key per row in key order, under its header; with no rows, removes it. */
  void writeRows(String name, String header, Map<String, Integer> rows) {
    StringBuilder out = new StringBuilder("# cerco baseline v1 " + header + "\n");
    new TreeMap<>(rows).forEach((key, number) -> out.append(number).append('\t').append(key).append('\n'));
    writeOrRemove(dir.resolve(name), out.toString(), rows.isEmpty());
  }

  private List<String[]> rows(Path file) {
    List<String[]> rows = new ArrayList<>();
    if (!Files.exists(file)) {
      return rows;
    }
    for (String line : read(file).split("\n")) {
      if (!line.isBlank() && !line.startsWith("#")) {
        rows.add(line.split("\t", 2));
      }
    }
    return rows;
  }

  private String read(Path file) {
    String text = baselineFile(file).text();
    boolean conflicted = text.lines().anyMatch(line -> line.startsWith("<<<<<<<") || line.startsWith(">>>>>>>"));
    if (conflicted && RECORDS.contains(file.getFileName().toString())) {
      String committed = committedSide(text);
      new Attempt("could not read the baseline file " + file)
          .run(() -> Files.writeString(file, committed, StandardCharsets.UTF_8));
      return committed;
    }
    if (conflicted) {
      throw new IllegalStateException("cerco: " + file + " has git conflict markers (<<<<<<< / >>>>>>>), left by a "
          + "merge or a stash pop. A person resolves it: `git checkout -- " + file + "` takes the committed one back");
    }
    return text;
  }

  /**
   * A conflicted file keeps the side of the commit it was merged into: what comes before `=======` in each block (the
   * HEAD side of a merge or a stash pop). Only for what cerco records of its own runs, never for what a person signed.
   */
  private String committedSide(String text) {
    return text.replaceAll("(?ms)^(\\|{7}|={7}).*?^>{7}[^\\n]*(\\n|\\z)", "").replaceAll("(?m)^<{7}[^\\n]*\\n", "");
  }

  private void writeOrRemove(Path file, String content, boolean empty) {
    baselineFile(file).writeOrDelete(empty ? "" : content);
  }

  private void write(Path file, String content) {
    baselineFile(file).write(content);
  }

  private TextFile baselineFile(Path file) {
    return new TextFile(file, "the baseline file " + file);
  }
}
