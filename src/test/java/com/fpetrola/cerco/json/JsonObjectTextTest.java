package com.fpetrola.cerco.json;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class JsonObjectTextTest {

  @Test
  void anEmptyObjectIsTwoBraces() {
    assertEquals("{}", new JsonObjectText().text());
  }

  @Test
  void membersAreWrittenInTheOrderTheyWereAddedWithStringsQuotedAndObjectsNested() {
    JsonObjectText inner = new JsonObjectText().with("b", "two\nlines");
    assertEquals("{\"a\":\"1\",\"inner\":{\"b\":\"two\\nlines\"},\"c\":\"\\\"\"}",
        new JsonObjectText().with("a", "1").with("inner", inner).with("c", "\"").text());
  }

  @Test
  void addingAMemberLeavesTheOriginalAsItWas() {
    JsonObjectText empty = new JsonObjectText();
    empty.with("a", "1");
    assertEquals("{}", empty.text());
  }
}
