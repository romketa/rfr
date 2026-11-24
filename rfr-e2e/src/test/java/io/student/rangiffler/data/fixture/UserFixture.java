package io.student.rangiffler.data.fixture;

import io.student.rangiffler.data.TestUser;

public interface UserFixture extends AutoCloseable {

  void create();

  TestUser user();

  @Override
  void close();
}
