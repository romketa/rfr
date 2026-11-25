package io.student.rangiffler.session.fixture;

import org.junit.jupiter.api.extension.ExtensionContext;

import java.io.IOException;

public interface SessionFixture<T> extends AutoCloseable {

  void create();

  T session();

  void report(ExtensionContext context) throws IOException;

  @Override
  void close();
}
