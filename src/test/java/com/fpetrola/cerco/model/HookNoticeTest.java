package com.fpetrola.cerco.model;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Optional;
import org.junit.jupiter.api.Test;

class HookNoticeTest {

  @Test
  void theLineIsTheSummaryAfterTheMark() {
    assertEquals("cerco hook notice: cerco RED in quick", new HookNotice("cerco RED in quick").line());
  }

  @Test
  void aMarkedLineReadsBackAndAnyOtherIsNone() {
    assertEquals(Optional.of(new HookNotice("cerco RED in quick")),
        HookNotice.parse(new HookNotice("cerco RED in quick").line()));
    assertEquals(Optional.empty(), HookNotice.parse("cerco RED in quick"));
  }
}
