package com.fpetrola.cerco.approval;

/**
 * Where a person reads what they are about to sign and answers whether they sign it: a terminal for approve, a script
 * in a test. It shows text as given and answers with what the person typed, the empty text when nothing was.
 */
public interface Ballot {

  void show(String text);

  String answer(String prompt);
}
