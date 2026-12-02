package com.fpetrola.cerco.surface;

import com.fpetrola.cerco.io.Directory;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * What a person signed of each module's surface: .cerco/surface/<module>.yaml, grouped by type and sorted, so a
 * diff of it reads as a change of design. A project that was never sealed adopts the seal as its modules stand
 * ({@link Adoption}); once it has one, a module without its file starts empty, so a new module is new surface like
 * any other. What leaves it is noted until the next signature ({@link DroppedLog}).
 */
public final class Seal {
  private final Path directory;
  private final DroppedLog dropped;

  public Seal(Path directory) {
    this.directory = directory;
    this.dropped = new DroppedLog(directory);
  }

  boolean covers(ModulePath module) {
    return store(module).covers();
  }

  /** The members offered that the seal lacks; none while the project waits for its first sealing. */
  public List<Member> unsigned(ModulePath module, List<Member> offered) {
    if (sealedFiles().isEmpty()) {
      return List.of();
    }
    Set<Signature> signed = store(module).read();
    return offered.stream().filter(member -> !signed.contains(member.signature())).toList();
  }

  /** The adoption of a project that was never sealed; none once anything is sealed. */
  public Optional<Adoption> adoption() {
    return sealedFiles().isEmpty() ? Optional.of(new Adoption(directory)) : Optional.empty();
  }

  /** Drops what the code no longer offers, and answers what was dropped, for the next signature to list. */
  public List<Signature> shrink(ModulePath module, List<Member> offered) {
    SealStore store = store(module);
    if (!store.covers()) {
      return List.of();
    }
    Set<Signature> signed = store.read();
    Set<Signature> kept = offered.stream().map(Member::signature).collect(Collectors.toSet());
    List<Signature> gone = signed.stream().filter(signature -> !kept.contains(signature)).toList();
    if (gone.isEmpty() && store.stillLegacy()) {
      store.write(signed);
    }
    if (!gone.isEmpty()) {
      signed.removeAll(gone);
      store.write(signed);
      dropped.add(module, gone);
    }
    return gone;
  }

  /** Grows the module's seal by these signatures: what a person signed. It closes the list of what was dropped. */
  public void grow(ModulePath module, List<Signature> signatures) {
    SealStore store = store(module);
    Set<Signature> signed = store.read();
    signed.addAll(signatures);
    store.write(signed);
    dropped.clear();
  }

  /** What left the seal since the last signature, `module: signature`, for the next one to list. */
  public List<String> dropped() {
    return dropped.entries();
  }

  /** What the module's seal holds, sorted. */
  public List<Signature> signed(ModulePath module) {
    return List.copyOf(store(module).read());
  }

  /** Whether the module's seal has no signature: never sealed, or sealed empty. */
  boolean holdsNothing(ModulePath module) {
    return store(module).read().isEmpty();
  }

  /** Whether some signature of the seal, of any module, says this: `Type#member`, or part of a signature. */
  boolean says(String fragment) {
    return sealedFiles().stream().flatMap(file -> new SealFile(file).signatures().stream())
        .anyMatch(signature -> signature.says(fragment));
  }

  /** Whether this exact signature was signed before: in the seal of some module, or dropped since the last signature. */
  boolean had(Signature signature) {
    return sealedFiles().stream().anyMatch(file -> new SealFile(file).signatures().contains(signature))
        || dropped.had(signature);
  }

  private SealStore store(ModulePath module) {
    return new SealStore(directory, module);
  }

  private List<Path> sealedFiles() {
    return new Directory(directory, "the seal " + directory).entries().stream()
        .filter(file -> file.getFileName().toString().matches(".*\\.(txt|yaml)") && !dropped.isKeptIn(file)).toList();
  }
}
