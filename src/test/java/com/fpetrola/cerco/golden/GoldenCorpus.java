package com.fpetrola.cerco.golden;

import com.fpetrola.cerco.engine.Parser;
import com.fpetrola.cerco.model.ParsedFile;
import com.fpetrola.cerco.model.SourceFile;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Stream;

/**
 * The frozen corpus under src/test/resources/golden/corpus, read as projects: cerco as it was at 5438a1d, then each
 * smell case (smells/&lt;test class&gt;/&lt;test&gt;), parsed under a pretend root as rules/Snippets does. Each
 * file is kept as .java.txt so that neither Maven nor a hook takes it for a source; the .txt leaves its name here.
 */
final class GoldenCorpus {
  static final Path HOME = Golden.HOME.resolve("corpus");
  private static final String SUFFIX = ".txt";
  private final Path root = Path.of("/project");
  private final Parser parser = new Parser();
  private final Path base;

  GoldenCorpus() {
    this(HOME);
  }

  GoldenCorpus(Path base) {
    this.base = base;
  }

  /** The fixed seal the surface rules run against, copied fresh for every run because they write to it. */
  Path seal() {
    return base.resolve("seal");
  }

  /** cerco first, then the smell cases in name order. */
  List<CorpusUnit> units() {
    List<CorpusUnit> units = new ArrayList<>();
    units.add(unit("cerco", base.resolve("cerco")));
    Path smells = base.resolve("smells");
    if (Files.isDirectory(smells)) {
      try (Stream<Path> cases = Files.walk(smells, 2)) {
        cases.filter(dir -> smells.relativize(dir).getNameCount() == 2 && Files.isDirectory(dir))
            .sorted(Comparator.comparing(Path::toString))
            .forEach(dir -> units.add(unit("smells/" + slashed(smells.relativize(dir)), dir)));
      } catch (IOException e) {
        throw new UncheckedIOException("could not list the smells of " + smells, e);
      }
    }
    return units;
  }

  private CorpusUnit unit(String name, Path dir) {
    List<ParsedFile> files;
    try (Stream<Path> found = Files.walk(dir)) {
      files = found.filter(file -> file.toString().endsWith(".java" + SUFFIX)).map(file -> parse(dir, file))
          .sorted(Comparator.comparing(ParsedFile::name)).toList();
    } catch (IOException e) {
      throw new UncheckedIOException("could not read the corpus " + dir, e);
    }
    return new CorpusUnit(name, files.stream().filter(file -> !isTest(file)).toList(),
        files.stream().filter(this::isTest).toList());
  }

  private boolean isTest(ParsedFile file) {
    return file.name().startsWith("src/test/") || file.name().contains("/src/test/");
  }

  private ParsedFile parse(Path dir, Path file) {
    String relative = slashed(dir.relativize(file));
    String name = relative.substring(0, relative.length() - SUFFIX.length());
    try {
      return parser.parse(new SourceFile(root, root.resolve(name)), Files.readString(file, StandardCharsets.UTF_8));
    } catch (IOException e) {
      throw new UncheckedIOException("could not read " + file, e);
    }
  }

  private String slashed(Path path) {
    return path.toString().replace(java.io.File.separatorChar, '/');
  }
}
