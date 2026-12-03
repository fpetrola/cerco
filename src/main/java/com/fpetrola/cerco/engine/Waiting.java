package com.fpetrola.cerco.engine;

/**
 * A problem of a run that only a person clears, with `mvn cerco:approve` at a terminal: what it is, said short (the
 * surface proposal, a baseline change), and the problem as the report says it. The step that says the problem knows
 * it is a person's, so the one line a person sees can lead with it without reading the text.
 */
public record Waiting(String what, String problem) {
}
