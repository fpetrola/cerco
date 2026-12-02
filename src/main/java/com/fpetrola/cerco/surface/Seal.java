package com.fpetrola.cerco.surface;

import com.fpetrola.cerco.io.Attempt;
import com.fpetrola.cerco.io.Directory;
import com.fpetrola.cerco.io.TextFile;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Collectors;

/**
 * What a person signed of each module's surface: .cerco/surface/<module>.yaml, grouped by type and sorted, so a
 * diff of it reads as a change of design. A project that was never sealed adopts the seal as its modules stand; once
 * it has one, a module without its file starts empty, so a new module is new surface like any other.
 */
public final class Seal {
  private static final String ROOT_MODULE = "_root";
  private static final String DROPPED = "dropped.txt";
  private final Path directory;
  private boolean adopting;

  public Seal(Path directory) {
    this.directory = directory;
  }

  public boolean covers(String module) {
    return Files.isRegularFile(fileOf(module)) || Files.isRegularFile(legacyOf(module));
  }

  /**
   * The members offered that the seal lacks; none while the project waits for its first sealing. Asking it ends an
   * adoption: a module adopted from here on would be a module that dodged the seal.
   */
  public List<Member> unsigned(String module, List<Member> offered) {
    adopting = false;
    if (sealedFiles().isEmpty()) {
      return List.of();
    }
    Set<String> signed = read(module);
    return offered.stream().filter(member -> !signed.contains(member.signature())).toList();
  }

  /**
   * Seals the module as it stands, when the project was never sealed: how a project adopts the seal. Every module of
   * that first whole run is adopted, until the run asks what is unsigned.
   */
  public void adopt(String module, List<Member> offered) {
    if (!covers(module) && (adopting || sealedFiles().isEmpty())) {
      adopting = true;
      write(module, signatures(offered));
    }
  }

  /** Drops what the code no longer offers, and answers what was dropped, for the next signature to list. */
  public List<String> shrink(String module, List<Member> offered) {
    if (!covers(module)) {
      return List.of();
    }
    Set<String> signed = read(module);
    Set<String> kept = signatures(offered);
    List<String> dropped = signed.stream().filter(signature -> !kept.contains(signature)).toList();
    if (dropped.isEmpty() && Files.isRegularFile(legacyOf(module))) {
      write(module, signed);
    }
    if (!dropped.isEmpty()) {
      signed.removeAll(dropped);
      write(module, signed);
      Set<String> log = lines(directory.resolve(DROPPED));
      dropped.forEach(signature -> log.add(module + ": " + signature));
      write(directory.resolve(DROPPED), log);
    }
    return dropped;
  }

  /** Grows the module's seal by these signatures: what a person signed. It closes the list of what was dropped. */
  public void grow(String module, List<String> signatures) {
    Set<String> signed = read(module);
    signed.addAll(signatures);
    write(module, signed);
    Path dropped = directory.resolve(DROPPED);
    new Attempt("could not clear " + dropped).run(() -> Files.deleteIfExists(dropped));
  }

  /** What left the seal since the last signature, `module: signature`, for the next one to list. */
  public List<String> dropped() {
    return List.copyOf(lines(directory.resolve(DROPPED)));
  }

  /** What the module's seal holds, sorted. */
  public List<String> signed(String module) {
    return List.copyOf(read(module));
  }

  /** Whether the module's seal has no signature: never sealed, or sealed empty. */
  boolean holdsNothing(String module) {
    return read(module).isEmpty();
  }

  /** Whether some signature of the seal, of any module, says this: `Type#member`, or part of a signature. */
  boolean says(String fragment) {
    return sealedFiles().stream()
        .flatMap(file -> new SealFile(file).signatures().stream()).anyMatch(signature -> signature.contains(fragment));
  }

  /** Whether this exact signature was signed before: in the seal of some module, or dropped since the last signature. */
  boolean had(String signature) {
    return sealedFiles().stream().anyMatch(file -> new SealFile(file).signatures().contains(signature))
        || dropped().stream().anyMatch(gone -> gone.endsWith(": " + signature));
  }

  private Set<String> signatures(List<Member> offered) {
    return offered.stream().map(Member::signature).collect(Collectors.toCollection(TreeSet::new));
  }

  private Path fileOf(String module) {
    return directory.resolve(named(module) + ".yaml");
  }

  /** Where versions before 0.23 kept the module's seal: read until the next write turns it into YAML. */
  private Path legacyOf(String module) {
    return directory.resolve(named(module) + ".txt");
  }

  private String named(String module) {
    return module.isEmpty() ? ROOT_MODULE : module.replace('/', '.');
  }

  private Set<String> read(String module) {
    return new SealFile(Files.isRegularFile(fileOf(module)) ? fileOf(module) : legacyOf(module)).signatures();
  }

  private void write(String module, Set<String> signatures) {
    new SealFile(fileOf(module)).write(module, signatures);
    new TextFile(legacyOf(module), legacyOf(module).toString()).delete();
  }

  private Set<String> lines(Path file) {
    if (!Files.isRegularFile(file)) {
      return new TreeSet<>();
    }
    return keptIn(file).text().lines().filter(line -> !line.isBlank())
        .collect(Collectors.toCollection(TreeSet::new));
  }

  /** One line each, ended as the platform ends lines. */
  private void write(Path file, Set<String> lines) {
    keptIn(file).write(lines.stream().map(line -> line + System.lineSeparator()).collect(Collectors.joining()));
  }

  private TextFile keptIn(Path file) {
    return new TextFile(file, "the seal " + file);
  }

  private List<Path> sealedFiles() {
    return new Directory(directory, "the seal " + directory).entries().stream()
        .filter(file -> file.getFileName().toString().matches(".*\\.(txt|yaml)")
            && !file.getFileName().toString().equals(DROPPED)).toList();
  }
}
