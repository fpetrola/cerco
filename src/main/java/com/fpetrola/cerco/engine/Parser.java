package com.fpetrola.cerco.engine;

import com.fpetrola.cerco.io.Attempt;
import com.fpetrola.cerco.model.Digest;
import com.fpetrola.cerco.model.ParsedFile;
import com.fpetrola.cerco.model.SourceFile;
import com.github.javaparser.JavaParser;
import com.github.javaparser.ParseResult;
import com.github.javaparser.ParserConfiguration;
import com.github.javaparser.Problem;
import com.github.javaparser.ast.CompilationUnit;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

/** Parses sources with JavaParser, in parallel, without comments: the rules read structure, not prose. */
public final class Parser {
  private final ParserConfiguration configuration = new ParserConfiguration()
      .setLanguageLevel(ParserConfiguration.LanguageLevel.JAVA_21)
      .setAttributeComments(false);

  public List<ParsedFile> parseAll(List<SourceFile> files) {
    return files.parallelStream().map(this::parse).sorted(Comparator.comparing(ParsedFile::name)).toList();
  }

  public ParsedFile parse(SourceFile file) {
    byte[] bytes = new Attempt("could not read " + file.absolute()).get(() -> Files.readAllBytes(file.absolute()));
    return parse(file, new String(bytes, StandardCharsets.UTF_8));
  }

  public ParsedFile parse(SourceFile file, String text) {
    int lines = (int) text.lines().count();
    ParseResult<CompilationUnit> result = new JavaParser(configuration).parse(text);
    Optional<CompilationUnit> unit = result.isSuccessful() ? result.getResult() : Optional.empty();
    if (unit.isPresent()) {
      return new ParsedFile(file, unit, Optional.empty(), lines, Digest.of(unit.get().toString()).hex());
    }
    String problem = result.getProblems().stream().map(Problem::getVerboseMessage).findFirst()
        .orElse("the parser produced no tree");
    return new ParsedFile(file, Optional.empty(), Optional.of(problem.replaceAll("\\s+", " ")), lines,
        Digest.of(text).hex());
  }
}
