package com.fpetrola.cerco.rules;

import com.fpetrola.cerco.model.Harvest;
import com.fpetrola.cerco.model.ParsedFile;
import java.util.ArrayList;
import java.util.List;
import java.util.function.BiConsumer;
import java.util.function.Function;

/**
 * The one way a rule runs: it keeps what each file shows it in a state of its own, and makes its harvest of that
 * state at the end. What it keeps holds no syntax tree, so a run has one tree alive at a time.
 *
 * @param <S> what the run keeps between files
 */
final class CollectingRun<S> implements Inspection {
  private final S state;
  private final BiConsumer<ParsedFile, S> seen;
  private final BiConsumer<ParsedFile, S> heard;
  private final Function<S, Harvest> harvester;

  CollectingRun(S state, BiConsumer<ParsedFile, S> seen, BiConsumer<ParsedFile, S> heard,
      Function<S, Harvest> harvester) {
    this.state = state;
    this.seen = seen;
    this.heard = heard;
    this.harvester = harvester;
  }

  /** A run that keeps everything each file yields, in the order the files came, and hears no test. */
  static <T> CollectingRun<List<T>> of(Function<ParsedFile, List<T>> yielded, Function<List<T>, Harvest> harvester) {
    return new CollectingRun<>(new ArrayList<>(), (file, kept) -> kept.addAll(yielded.apply(file)), (use, kept) -> {
    }, harvester);
  }

  @Override
  public void visit(ParsedFile file) {
    seen.accept(file, state);
  }

  @Override
  public void hear(ParsedFile use) {
    heard.accept(use, state);
  }

  @Override
  public Harvest harvest() {
    return harvester.apply(state);
  }
}
