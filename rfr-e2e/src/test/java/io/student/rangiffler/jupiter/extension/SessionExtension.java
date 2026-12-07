package io.student.rangiffler.jupiter.extension;

import io.student.rangiffler.jupiter.annotation.Session;
import io.student.rangiffler.jupiter.annotation.User;
import io.student.rangiffler.session.GuestSession;
import io.student.rangiffler.session.UserSession;
import io.student.rangiffler.session.fixture.GuestSessionFixture;
import io.student.rangiffler.session.fixture.SessionFixture;
import io.student.rangiffler.session.fixture.UserSessionFixture;
import org.junit.jupiter.api.extension.AfterTestExecutionCallback;
import org.junit.jupiter.api.extension.BeforeEachCallback;
import org.junit.jupiter.api.extension.ExtensionConfigurationException;
import org.junit.jupiter.api.extension.ExtensionContext;
import org.junit.jupiter.api.extension.ParameterContext;
import org.junit.jupiter.api.extension.ParameterResolutionException;
import org.junit.jupiter.api.extension.ParameterResolver;

import java.io.IOException;
import java.lang.reflect.Parameter;

public class SessionExtension implements BeforeEachCallback,
    AfterTestExecutionCallback, ParameterResolver {

  private static final ExtensionContext.Namespace NAMESPACE = ExtensionContext.Namespace.create(
      SessionExtension.class);

  @Override
  public void beforeEach(ExtensionContext context) {
    ExtensionContext.Store store = context.getStore(NAMESPACE);
    Parameter[] parameters = context.getRequiredTestMethod().getParameters();
    for (int index = 0; index < parameters.length; index++) {
      if (isSessionParameter(parameters[index], context)) {
        SessionFixture<?> fixture = fixture(parameters[index], index, context);
        store.put(parameters[index], fixture);
        fixture.create();
      }
    }
  }

  @Override
  public void afterTestExecution(ExtensionContext context) throws IOException {
    ExtensionContext.Store store = context.getStore(NAMESPACE);
    for (Parameter parameter : context.getRequiredTestMethod().getParameters()) {
      SessionFixture<?> fixture = store.get(parameter, SessionFixture.class);
      if (fixture != null) {
        fixture.report(context);
      }
    }
  }

  @Override
  public boolean supportsParameter(ParameterContext parameterContext,
      ExtensionContext extensionContext) {
    return isSessionParameter(parameterContext.getParameter(), extensionContext);
  }

  @Override
  public Object resolveParameter(ParameterContext parameterContext,
      ExtensionContext extensionContext) {
    SessionFixture<?> fixture = extensionContext.getStore(NAMESPACE)
        .get(parameterContext.getParameter(), SessionFixture.class);
    if (fixture == null) {
      throw new ParameterResolutionException(
          "SessionFixture for parameter " + parameterContext.getParameter().getName()
              + " of " + parameterContext.getDeclaringExecutable().getName()
              + " is missing from the store");
    }
    return fixture.session();
  }

  private static SessionFixture<?> fixture(Parameter parameter, int index,
      ExtensionContext context) {
    boolean withUser = parameter.isAnnotationPresent(User.class);
    if (withUser != (parameter.getType() == UserSession.class)) {
      throw new ExtensionConfigurationException(
          "Parameter " + parameter.getName() + " of " + parameter.getDeclaringExecutable().getName()
              + " must be either @Session @User UserSession or @Session GuestSession");
    }
    GuestSessionFixture guest = new GuestSessionFixture(
        com.microsoft.playwright.impl.junit.BrowserExtension.getOrCreateBrowser(context),
        BrowserOptions.contextOptions(), parameter.getName(), index + 1);
    return withUser ? new UserSessionFixture(guest, UserExtension.user(context, index)) : guest;
  }

  private static boolean isSessionParameter(Parameter parameter, ExtensionContext context) {
    return parameter.isAnnotationPresent(Session.class)
        && (parameter.getType() == UserSession.class || parameter.getType() == GuestSession.class)
        && context.getTestMethod().filter(parameter.getDeclaringExecutable()::equals).isPresent();
  }
}
