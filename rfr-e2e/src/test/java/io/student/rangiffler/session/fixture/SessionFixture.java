package io.student.rangiffler.session.fixture;

import org.junit.jupiter.api.extension.ExtensionContext;

public interface SessionFixture<T> extends AutoCloseable {

  void create();

  T session();

  void report(ExtensionContext context);

  @Override
  void close();
}
