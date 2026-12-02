package com.fpetrola.cerco.maven;

import com.fpetrola.cerco.engine.FullScope;
import com.fpetrola.cerco.engine.PartialScope;
import com.fpetrola.cerco.engine.Scope;
import com.fpetrola.cerco.engine.SourceTree;
import com.fpetrola.cerco.model.Settings;
import com.fpetrola.cerco.model.SourceFile;
import java.nio.file.Path;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * Which sources a goal reads from the reactor: all of it (audit, approve, a freeze), one module (check), or the files
 * an edit touched (quick). The sources of a module are judged, its tests too when the settings say so; the tests of
 * the whole reactor are always heard.
 */
final class ScopeChoice {
  private final Path root;
  private final Settings settings;
  private final List<ModuleRoots> reactor;

  ScopeChoice(Path root, Settings settings, List<ModuleRoots> reactor) {
    this.root = root;
    this.settings = settings;
    this.reactor = List.copyOf(reactor);
  }

  /** The whole reactor as one run reads it: its sources judged, its tests heard. */
  Scope whole() {
    return new FullScope("reactor", sources(), tests());
  }

  /** One module, or the whole project when it is the only module and sits at the root. */
  Scope forModule(ModuleRoots module) {
    boolean wholeProject = module.basedir().equals(root) && reactor.size() == 1;
    return wholeProject ? whole() : new PartialScope(module.name(), sourcesOf(module));
  }

  /** The reactor's sources among the files an edit touched; nothing when none of them is one. */
  Optional<Scope> touched(Collection<Path> changed) {
    Set<SourceFile> candidates = changed.stream()
        .map(path -> new SourceFile(root, path.toAbsolutePath().normalize())).collect(Collectors.toSet());
    List<SourceFile> files = sources().stream().filter(candidates::contains).toList();
    return files.isEmpty() ? Optional.empty() : Optional.of(new PartialScope("quick", files));
  }

  /** Each module's judged sources, named by where the module is under the root, in reactor order. */
  Map<String, List<SourceFile>> byModule() {
    Map<String, List<SourceFile>> modules = new LinkedHashMap<>();
    reactor.forEach(module -> modules.put(root.relativize(module.basedir()).toString(), sourcesOf(module)));
    return modules;
  }

  List<SourceFile> sourcesOf(ModuleRoots module) {
    Stream<Path> roots = module.sources().stream();
    if (settings.includeTests()) {
      roots = Stream.concat(roots, module.tests().stream());
    }
    return new SourceTree(root, settings.generatedGlobs()).under(roots.toList());
  }

  /** The tests of the reactor: never judged, heard by the rules that ask who uses what. */
  List<SourceFile> tests() {
    return new SourceTree(root, settings.generatedGlobs()).under(reactor.stream()
        .flatMap(module -> module.tests().stream()).toList());
  }

  private List<SourceFile> sources() {
    return reactor.stream().flatMap(module -> sourcesOf(module).stream()).toList();
  }
}
