package com.fpetrola.cerco.surface;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

/** At which reach each exposure is surface, and what the written types of a signature say. */
class ExposureTest {

  private List<Reach> reaches(Openness openness, MemberKind kind) {
    return Stream.of(Reach.values()).filter(new Exposure(openness, kind)::within).toList();
  }

  @Test
  void aPromiseIsSurfaceAtEveryReachItsOpennessAllows() {
    assertEquals(List.of(Reach.values()), reaches(Openness.PUBLIC, MemberKind.PROMISE));
    assertEquals(List.of(Reach.PROMISES, Reach.ALL), reaches(Openness.PACKAGE, MemberKind.PROMISE));
    assertEquals(List.of(), reaches(Openness.PRIVATE, MemberKind.PROMISE));
  }

  @Test
  void anEntranceIsAPromiseOnlyWhenPublic() {
    assertEquals(List.of(Reach.PROMISES, Reach.PUBLIC, Reach.ALL), reaches(Openness.PUBLIC, MemberKind.ENTRANCE));
    assertEquals(List.of(Reach.ALL), reaches(Openness.PACKAGE, MemberKind.ENTRANCE));
  }

  @Test
  void anyOtherOfferIsSurfaceOnlyByHowOpenItIs() {
    assertEquals(List.of(Reach.PUBLIC, Reach.ALL), reaches(Openness.PUBLIC, MemberKind.OFFER));
    assertEquals(List.of(Reach.ALL), reaches(Openness.PACKAGE, MemberKind.OFFER));
  }

  @Test
  void aFlagIsTakenNotAnswered() {
    assertEquals(Set.of(Hint.FLAG, Hint.TEXT), Hint.of(List.of("boolean", "String..."), Optional.of("void")));
    assertEquals(Set.of(), Hint.of(List.of(), Optional.of("Boolean")));
    assertEquals(Set.of(Hint.FUNCTION, Hint.OBJECT), Hint.of(List.of("java.util.function.Supplier<Object>"),
        Optional.empty()));
  }
}
