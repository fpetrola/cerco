package com.fpetrola.cerco.form;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

class FieldRuleTest {

  @Test
  void atLeastCountsWhatIsWrittenWithoutTheSpaceAround() {
    assertTrue(new AtLeast(3).admits("  abc \n"));
    assertFalse(new AtLeast(3).admits("  ab \n"));
    assertFalse(new AtLeast(1).admits(" \n\t"));
    assertEquals(List.of(), new AtLeast(3).problems("abc", "Cause: why"));
    assertEquals(List.of("Cause: why (at least 3 characters)"), new AtLeast(3).problems("ab", "Cause: why"));
  }

  @Test
  void noneWithReasonAsksForNoneAndAReasonLongEnough() {
    FieldRule exact = NoneWithReason.exact(10);
    assertTrue(exact.admits("none: because"));
    assertFalse(exact.admits("None: because"));
    assertFalse(exact.admits("none: why"));
    assertTrue(NoneWithReason.anyCase(10).admits("None: because"));
    assertEquals(List.of("Elsewhere: or none"), exact.problems("x", "Elsewhere: or none"));
  }

  @Test
  void placesExistAsksForAtLeastThatManyPlacesThatAreThere() {
    FieldRule two = new PlacesExist(text -> text.split(",").length, 2);
    assertTrue(two.admits("a,b"));
    assertFalse(two.admits("a"));
  }

  @Test
  void oneOfAdmitsOnlyWhatItLists() {
    assertTrue(new OneOf(Set.of("a", "b")).admits("a"));
    assertFalse(new OneOf(Set.of("a", "b")).admits("c"));
    assertFalse(new OneOf(Set.of("a", "b")).admits(null));
  }

  @Test
  void eitherRuleAdmits() {
    FieldRule either = new AtLeast(5).or(new OneOf(Set.of("x")));
    assertTrue(either.admits("x"));
    assertTrue(either.admits("xxxxx"));
    assertFalse(either.admits("y"));
  }
}
