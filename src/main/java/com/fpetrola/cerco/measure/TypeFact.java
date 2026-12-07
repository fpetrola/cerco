package com.fpetrola.cerco.measure;

import java.util.Optional;

/** What the mirror keeps of one type: its name, the class it extends, its methods, its fields, whether only data. */
record TypeFact(String name, Optional<String> extended, int methods, int fields, boolean onlyData) {
}
