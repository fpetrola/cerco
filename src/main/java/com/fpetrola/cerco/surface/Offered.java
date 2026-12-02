package com.fpetrola.cerco.surface;

import com.fpetrola.cerco.model.ParsedFile;
import com.fpetrola.cerco.model.Where;
import com.github.javaparser.ast.Node;
import com.github.javaparser.ast.body.BodyDeclaration;
import com.github.javaparser.ast.body.CallableDeclaration;
import com.github.javaparser.ast.body.EnumDeclaration;
import com.github.javaparser.ast.body.FieldDeclaration;
import com.github.javaparser.ast.body.MethodDeclaration;
import com.github.javaparser.ast.body.Parameter;
import com.github.javaparser.ast.body.RecordDeclaration;
import com.github.javaparser.ast.body.TypeDeclaration;
import com.github.javaparser.ast.nodeTypes.modifiers.NodeWithAccessModifiers;
import com.github.javaparser.ast.type.Type;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * What one file offers to others: its types, top-level and nested, with the members each declares itself. A method
 * marked as overriding is not offered here, its supertype offers it; neither is the accessor a record writes for one
 * of its components, nor anything in a local or anonymous class.
 */
public final class Offered {
  private final ParsedFile file;
  private final List<Member> members = new ArrayList<>();

  public Offered(ParsedFile file) {
    this.file = file;
    file.unit().ifPresent(unit -> unit.getTypes().forEach(type -> walk(type, Host.TOP)));
  }

  public List<Member> members() {
    return List.copyOf(members);
  }

  /**
   * A type the members of a file sit in: its name, how open it is once what encloses it is counted, and its kind.
   * The top of a file is as open as can be, and makes nothing public that does not say so.
   */
  private record Host(String type, Openness open, TypeKind kind) {
    static final Host TOP = new Host("", Openness.PUBLIC, TypeKind.CLASS);

    /** How open a declaration here is: what its modifiers say, or what this kind of type makes them. */
    Openness opennessOf(NodeWithAccessModifiers<?> declared) {
      Openness said = declared.isPrivate() ? Openness.PRIVATE
          : declared.isPublic() ? Openness.PUBLIC : kind.unsaid();
      return said.within(open);
    }

    /** The type declared here, as a host of its own members. */
    Host nested(TypeDeclaration<?> type) {
      return new Host(type.getFullyQualifiedName().orElse(type.getNameAsString()), opennessOf(type),
          TypeKind.of(type));
    }
  }

  private void walk(TypeDeclaration<?> type, Host enclosing) {
    Host host = enclosing.nested(type);
    add(host.kind().signature(host.type()), new Exposure(host.open(), host.kind().operations()),
        Set.of(), type);
    type.getMembers().forEach(member -> offer(host, member));
    type.toRecordDeclaration().ifPresent(record -> components(host, record));
    type.toEnumDeclaration().ifPresent(enumeration -> constants(host, enumeration));
  }

  private void offer(Host host, BodyDeclaration<?> member) {
    member.toTypeDeclaration().ifPresent(nested -> walk(nested, host));
    member.toMethodDeclaration().filter(method -> !method.isAnnotationPresent("Override") && !accessor(method))
        .ifPresent(method -> callable(host, method.getNameAsString(), method, Optional.of(method.getType()),
            method.isStatic() ? host.kind().entrances() : host.kind().operations()));
    member.toConstructorDeclaration().filter(constructor -> !constructor.findAncestor(TypeDeclaration.class)
        .map(TypeDeclaration::isEnumDeclaration).orElse(false))
        .ifPresent(constructor -> callable(host, "<init>", constructor, Optional.empty(), host.kind().entrances()));
    member.toFieldDeclaration().ifPresent(field -> fields(host, field));
  }

  private void callable(Host host, String name, CallableDeclaration<?> callable, Optional<Type> returns,
      MemberKind kind) {
    String parameters = callable.getParameters().stream().map(this::written).collect(Collectors.joining(", "));
    String answer = returns.map(type -> ": " + type.asString()).orElse("");
    String generics = callable.getTypeParameters().isEmpty() ? "" : "<" + callable.getTypeParameters().stream()
        .map(Node::toString).collect(Collectors.joining(", ")) + "> ";
    Set<Hint> hints = Hint.of(callable.getParameters().stream().map(parameter -> parameter.getType().asString())
        .toList(), returns.map(Type::asString));
    add(Signature.ofMember(host.type(), generics + name + "(" + parameters + ")" + answer),
        new Exposure(host.opennessOf(callable), kind), hints, callable);
  }

  private void components(Host host, RecordDeclaration record) {
    record.getParameters().forEach(component -> add(Signature.ofMember(host.type(), component.getNameAsString()
        + ": " + component.getType().asString()), new Exposure(host.open(), MemberKind.OFFER),
        Hint.of(List.of(), Optional.of(component.getType().asString())), component));
  }

  private void constants(Host host, EnumDeclaration enumeration) {
    enumeration.getEntries().forEach(constant -> add(Signature.ofMember(host.type(), constant.getNameAsString()),
        new Exposure(host.open(), MemberKind.OFFER), Set.of(), constant));
  }

  private void fields(Host host, FieldDeclaration field) {
    Exposure exposure = new Exposure(host.opennessOf(field), MemberKind.OFFER);
    field.getVariables().forEach(variable -> add(Signature.ofMember(host.type(), variable.getNameAsString() + ": "
        + variable.getType().asString()), exposure, Hint.of(List.of(), Optional.of(variable.getType().asString())),
        variable));
  }

  private void add(Signature signature, Exposure exposure, Set<Hint> hints, Node declared) {
    int line = declared.getBegin().map(position -> position.line).orElse(0);
    members.add(new Member(signature, exposure, hints, new Where(file.name(), line, signature.text())));
  }

  /** A method a record would write anyway: no parameters and the name of one of its components. */
  private boolean accessor(MethodDeclaration method) {
    return method.getParameters().isEmpty() && method.findAncestor(RecordDeclaration.class)
        .filter(record -> record.getParameters().stream()
            .anyMatch(component -> component.getNameAsString().equals(method.getNameAsString())))
        .isPresent();
  }

  private String written(Parameter parameter) {
    return parameter.getType().asString() + (parameter.isVarArgs() ? "..." : "");
  }
}
