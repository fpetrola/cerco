package com.fpetrola.cerco.json;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class JsonMembersTest {

  @Test
  void anEmptyObjectIsTwoBraces() {
    assertEquals("{}", new JsonMembers().text());
  }

  @Test
  void membersAreWrittenInTheOrderTheyWereAddedWithStringsQuotedAndObjectsNested() {
    JsonMembers inner = new JsonMembers().with("b", "two\nlines");
    assertEquals("{\"a\":\"1\",\"inner\":{\"b\":\"two\\nlines\"},\"c\":\"\\\"\"}",
        new JsonMembers().with("a", "1").with("inner", inner).with("c", "\"").text());
  }

  @Test
  void addingAMemberLeavesTheOriginalAsItWas() {
    JsonMembers empty = new JsonMembers();
    empty.with("a", "1");
    assertEquals("{}", empty.text());
  }
}
