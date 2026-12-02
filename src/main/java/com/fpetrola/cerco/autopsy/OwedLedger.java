package com.fpetrola.cerco.autopsy;

import com.fpetrola.cerco.io.Attempt;
import com.fpetrola.cerco.io.Directory;
import com.fpetrola.cerco.io.TextFile;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.TreeSet;

/**
 * The autopsies owed, under .cerco/autopsies where the agent cannot write: one file per autopsy, its rule on the
 * first line and the solved keys after it. The form the agent fills lives elsewhere; this is what says it is owed,
 * so deleting the form only brings it back.
 */
public final class OwedLedger {
  private static final String SUFFIX = ".owed";
  private final Path dir;

  public OwedLedger(Path dir) {
    this.dir = dir;
  }

  /** One owed autopsy: its id, the rule whose findings went away, and their keys. */
  public record Entry(String id, String ruleId, List<String> keys) {

    Solved solved() {
      return new Solved(ruleId, keys);
    }
  }

  public List<Entry> open() {
    return new Directory(dir, "the owed autopsies in " + dir).filesEndingIn(SUFFIX).stream().map(this::entry)
        .toList();
  }

  public Optional<Entry> openFor(String ruleId) {
    return open().stream().filter(entry -> entry.ruleId().equals(ruleId)).findFirst();
  }

  public boolean holds(String id) {
    return Files.exists(file(id));
  }

  /** Owes an autopsy for these keys, adding them to the one already open for the rule when there is one. */
  public Entry owe(String id, Solved solved) {
    Entry existing = openFor(solved.ruleId()).orElse(new Entry(id, solved.ruleId(), List.of()));
    TreeSet<String> keys = new TreeSet<>(existing.keys());
    keys.addAll(solved.keys());
    Entry entry = new Entry(existing.id(), solved.ruleId(), List.copyOf(keys));
    StringBuilder out = new StringBuilder(entry.ruleId()).append('\n');
    entry.keys().forEach(key -> out.append(key).append('\n'));
    new TextFile(file(entry.id()), "the owed autopsy " + entry.id()).write(out);
    return entry;
  }

  public void settle(String id) {
    new Attempt("could not settle the autopsy " + id).run(() -> Files.deleteIfExists(file(id)));
  }

  private Entry entry(Path file) {
    String name = file.getFileName().toString();
    List<String> lines = new ArrayList<>(new TextFile(file, "the owed autopsy " + file).text().lines()
        .map(String::strip).filter(line -> !line.isEmpty()).toList());
    String ruleId = lines.isEmpty() ? "" : lines.remove(0);
    return new Entry(name.substring(0, name.length() - SUFFIX.length()), ruleId, List.copyOf(lines));
  }

  private Path file(String id) {
    return dir.resolve(id + SUFFIX);
  }
}
