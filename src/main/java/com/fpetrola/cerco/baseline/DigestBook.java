package com.fpetrola.cerco.baseline;

import com.fpetrola.cerco.model.Digest;
import com.fpetrola.cerco.model.Settings;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;

/**
 * What cerco keeps of its own runs beside the baseline: the digest of each file's code ({@value #DIGESTS}), and of the
 * whole project at the last full run and of this cerco's defaults ({@value #SELF}). A digest and a name per line,
 * apart by a tab. A git conflict in either has nothing for a person to decide: the store resolves it to the committed
 * side.
 */
public final class DigestBook {
  /** The record of each file's digest. */
  static final String DIGESTS = "digests";
  /** The record of the project's digest and of this cerco's defaults. */
  static final String SELF = "self";
  private static final String DEFAULTS = "defaults";
  private static final String PROJECT = "project";
  private final BaselineStore store;

  public DigestBook(BaselineStore store) {
    this.store = store;
  }

  /** The digest of each file as last kept, by the file's name. */
  public Map<String, String> files() {
    return read(DIGESTS);
  }

  /** Whether the whole project has the digest it had at the last full run. */
  public boolean projectIs(String digest) {
    return digest.equals(read(SELF).get(PROJECT));
  }

  /** Keeps the digests of a run over part of the project, and this cerco's defaults if none were kept. */
  public void keepSome(Map<String, String> files) {
    write(DIGESTS, files);
    Map<String, String> self = read(SELF);
    self.putIfAbsent(DEFAULTS, defaults());
    write(SELF, self);
  }

  /** Keeps the digests of a run over the whole project, the project's own, and this cerco's defaults if none were. */
  public void keepAll(Map<String, String> files, String project) {
    write(DIGESTS, files);
    Map<String, String> self = read(SELF);
    self.putIfAbsent(DEFAULTS, defaults());
    self.put(PROJECT, project);
    write(SELF, self);
  }

  /** What only a person settles when this cerco's defaults are not the ones the baseline was kept with. */
  public Optional<String> defaultsChanged() {
    return Optional.of(read(SELF).getOrDefault(DEFAULTS, defaults())).filter(recorded -> !recorded.equals(defaults()))
        .map(recorded -> "this cerco's defaults are not the ones the baseline was kept with (now "
            + Settings.DEFAULTS.fingerprint() + "): defaults change only when a person accepts it, `mvn cerco:approve`");
  }

  /** A person accepted this cerco's defaults as they are. */
  public void acceptDefaults() {
    Map<String, String> self = read(SELF);
    self.put(DEFAULTS, defaults());
    write(SELF, self);
  }

  private String defaults() {
    return Digest.of(Settings.DEFAULTS.fingerprint()).hex();
  }

  private Map<String, String> read(String name) {
    Map<String, String> values = new TreeMap<>();
    store.lines(name).stream().map(line -> line.split("\t", 2)).forEach(pair -> values.put(pair[1], pair[0]));
    return values;
  }

  private void write(String name, Map<String, String> values) {
    store.writeLines(name, new TreeMap<>(values).entrySet().stream().map(entry -> entry.getValue() + "\t" + entry.getKey()).toList());
  }
}
