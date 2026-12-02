package com.fpetrola.cerco.golden;

import com.fpetrola.cerco.model.ParsedFile;
import java.util.List;

/** One project of the frozen corpus: the sources the rules judge, and the tests they hear. */
record CorpusUnit(String name, List<ParsedFile> sources, List<ParsedFile> tests) {
}
