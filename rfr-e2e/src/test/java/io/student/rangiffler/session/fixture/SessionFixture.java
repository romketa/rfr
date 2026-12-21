package io.student.rangiffler.session.fixture;

import org.junit.jupiter.api.extension.ExtensionContext;

import java.util.Optional;

public interface SessionFixture<T> extends AutoCloseable {

  void create();

  T session();

  void report(ExtensionContext context, Optional<Throwable> failure);

  @Override
  void close();
}
