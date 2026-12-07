package com.fpetrola.cerco.measure;

import com.github.javaparser.ast.body.RecordDeclaration;
import com.github.javaparser.ast.body.TypeDeclaration;
import java.util.List;

/** What one type measures: its own methods and their shapes, and the fields its instances hold. */
public final class TypeShape {
  private final TypeDeclaration<?> type;

  public TypeShape(TypeDeclaration<?> type) {
    this.type = type;
  }

  /** The methods the type declares itself: no constructor, nothing of a type nested in it. */
  public int methods() {
    return type.getMethods().size();
  }

  /** Instance fields, and a record's components; static fields are not the instance's. */
  public int fields() {
    int declared = type.getFields().stream().filter(field -> !field.isStatic())
        .mapToInt(field -> field.getVariables().size()).sum();
    return declared + type.toRecordDeclaration().map(RecordDeclaration::getParameters).map(List::size).orElse(0);
  }

  /** The shape of each method the type declares itself. */
  public List<MethodShape> shapes() {
    return type.getMethods().stream().map(MethodShape::new).toList();
  }
}
