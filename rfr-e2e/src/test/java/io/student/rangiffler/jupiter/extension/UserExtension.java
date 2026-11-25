package io.student.rangiffler.jupiter.extension;

import io.student.rangiffler.data.TestProfile;
import io.student.rangiffler.data.TestUser;
import io.student.rangiffler.data.fixture.UserFixture;
import io.student.rangiffler.data.fixture.UserRequest;
import io.student.rangiffler.jupiter.annotation.User;
import io.student.rangiffler.session.UserSession;
import org.junit.jupiter.api.extension.BeforeEachCallback;
import org.junit.jupiter.api.extension.ExtensionContext;
import org.junit.jupiter.api.extension.ParameterContext;
import org.junit.jupiter.api.extension.ParameterResolutionException;
import org.junit.jupiter.api.extension.ParameterResolver;

import java.lang.reflect.Parameter;
import java.util.Arrays;

/**
 * Creates a {@link UserFixture} for every {@link TestUser} or {@link UserSession} parameter of the
 * test method annotated with {@link User} before the test and resolves a {@link TestUser} parameter
 * to its user; the store closes each fixture once the test is over.
 */
public class UserExtension implements BeforeEachCallback, ParameterResolver {

  private static final ExtensionContext.Namespace NAMESPACE = ExtensionContext.Namespace.create(
      UserExtension.class);

  @Override
  public void beforeEach(ExtensionContext context) {
    ExtensionContext.Store store = context.getStore(NAMESPACE);
    Arrays.stream(context.getRequiredTestMethod().getParameters())
        .filter(parameter -> needsUser(parameter, context))
        .forEach(parameter -> {
          UserFixture fixture = request(parameter.getAnnotation(User.class)).fixture();
          store.put(parameter, fixture);
          fixture.create();
        });
  }

  @Override
  public boolean supportsParameter(ParameterContext parameterContext,
      ExtensionContext extensionContext) {
    return parameterContext.getParameter().getType() == TestUser.class
        && needsUser(parameterContext.getParameter(), extensionContext);
  }

  @Override
  public TestUser resolveParameter(ParameterContext parameterContext,
      ExtensionContext extensionContext) {
    return user(extensionContext, parameterContext.getIndex());
  }

  public static TestUser user(ExtensionContext context, int parameterIndex) {
    Parameter parameter = context.getRequiredTestMethod().getParameters()[parameterIndex];
    UserFixture fixture = context.getStore(NAMESPACE).get(parameter, UserFixture.class);
    if (fixture == null) {
      throw new ParameterResolutionException(
          "UserFixture for parameter " + parameter.getName()
              + " of " + parameter.getDeclaringExecutable().getName()
              + " is missing from the store");
    }
    return fixture.user();
  }

  private static UserRequest request(User user) {
    return new UserRequest(new TestProfile(user.firstname(), user.surname(), user.country()),
        user.friends(), user.incomeInvitations(), user.outcomeInvitations());
  }

  private static boolean needsUser(Parameter parameter, ExtensionContext context) {
    return parameter.isAnnotationPresent(User.class)
        && (parameter.getType() == TestUser.class || parameter.getType() == UserSession.class)
        && context.getTestMethod().filter(parameter.getDeclaringExecutable()::equals).isPresent();
  }
}
