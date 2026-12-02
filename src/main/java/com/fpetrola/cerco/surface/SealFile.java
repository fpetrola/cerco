package com.fpetrola.cerco.surface;

import com.fpetrola.cerco.io.TextFile;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.function.Function;

/**
 * One module's seal on disk. It is written as YAML grouped by type, so a person reads what each type promises and in
 * which module; the one-signature-per-line .txt of earlier versions is still read, and gives way to the YAML on the
 * next write. Only the shape cerco writes is read back: this is not a YAML parser.
 */
final class SealFile {
  private final Path file;

  SealFile(Path file) {
    this.file = file;
  }

  /** The signatures it holds, as the surface writes them; none when the file is not there. */
  Set<Signature> signatures() {
    Set<Signature> signatures = new TreeSet<>();
    if (!Files.isRegularFile(file)) {
      return signatures;
    }
    Function<String, SealLine> grammar = file.getFileName().toString().endsWith(".yaml") ? SealLine::parse
        : SealLine::parseLegacy;
    String type = "";
    for (String line : read()) {
      SealLine read = grammar.apply(line);
      type = read.typeAfter(type);
      read.signature(type).ifPresent(signatures::add);
    }
    return signatures;
  }

  /** Writes these signatures of the module, grouped by type. */
  void write(ModulePath module, Set<Signature> signatures) {
    Map<String, String> kinds = new TreeMap<>();
    Map<String, Set<String>> members = new TreeMap<>();
    for (Signature signature : signatures) {
      if (signature.isType()) {
        kinds.put(signature.type(), signature.kind());
      } else {
        members.computeIfAbsent(signature.type(), k -> new TreeSet<>()).add(signature.member());
      }
    }
    StringBuilder out = new StringBuilder("# What a person signed of this module's surface; cerco:approve grows it.\n");
    out.append("module: ").append(new YamlScalar(module.shown()).quoted()).append('\n');
    Set<String> types = new TreeSet<>(kinds.keySet());
    types.addAll(members.keySet());
    out.append(types.isEmpty() ? "types: {}\n" : "types:\n");
    for (String type : types) {
      out.append("  ").append(new YamlScalar(type).quoted()).append(":\n");
      if (kinds.containsKey(type)) {
        out.append("    kind: ").append(kinds.get(type)).append('\n');
      }
      Set<String> own = members.getOrDefault(type, Set.of());
      if (!own.isEmpty()) {
        out.append("    members:\n");
        own.forEach(member -> out.append("      - ").append(new YamlScalar(member).quoted()).append('\n'));
      }
    }
    sealFile().write(out);
  }

  private List<String> read() {
    List<String> lines = sealFile().text().lines().toList();
    if (lines.stream().anyMatch(line -> line.startsWith("<<<<<<<") || line.startsWith(">>>>>>>"))) {
      throw new IllegalStateException("cerco: the seal " + file + " has git conflict markers (<<<<<<< / >>>>>>>), "
          + "left by a merge or a stash pop. A person resolves it: `git checkout -- " + file + "`");
    }
    return lines;
  }

  private TextFile sealFile() {
    return new TextFile(file, "the seal " + file);
  }
}
