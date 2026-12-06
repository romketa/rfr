package io.student.rangiffler.jupiter.probe;

import com.microsoft.playwright.Browser;
import com.microsoft.playwright.junit.UsePlaywright;
import io.student.rangiffler.data.TestUser;
import io.student.rangiffler.data.db.AuthAccount;
import io.student.rangiffler.data.db.Profile;
import io.student.rangiffler.jupiter.annotation.ProbeTarget;
import io.student.rangiffler.jupiter.annotation.Session;
import io.student.rangiffler.jupiter.annotation.User;
import io.student.rangiffler.jupiter.extension.BrowserOptions;
import io.student.rangiffler.session.GuestSession;
import io.student.rangiffler.session.UserSession;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestReporter;
import org.junit.jupiter.api.extension.ExtensionConfigurationException;
import org.junit.jupiter.api.extension.ParameterResolutionException;
import org.junit.platform.engine.TestExecutionResult;
import org.junit.platform.engine.reporting.ReportEntry;
import org.junit.platform.testkit.engine.EngineExecutionResults;
import org.junit.platform.testkit.engine.EngineTestKit;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.stream.Collectors;

import static java.time.temporal.ChronoUnit.SECONDS;
import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;
import static org.junit.platform.engine.discovery.DiscoverySelectors.selectClass;

@UsePlaywright(BrowserOptions.class)
class SessionExtensionTest {

  private static final Duration SCENARIO_TIMEOUT = Duration.ofMinutes(2);

  @Test
  void shouldLogInSessionUserBeforeTestAndCleanUpAfter() {
    EngineExecutionResults results = run(LoggedInScenario.class);

    results.testEvents().assertStatistics(stats -> stats.succeeded(1));
    Map<String, String> published = published(results);
    assertEquals("true", published.get("authExists"));
    assertEquals("1", published.get("windows"));
    assertWindowsClosed(published);
    assertDeleted(published.get("username"));
  }

  @Test
  void shouldDeleteSessionUserAndCloseWindowWhenTestFails() {
    EngineExecutionResults results = run(FailingScenario.class);

    results.testEvents().assertStatistics(stats -> stats.failed(1));
    assertEquals("The scenario fails on purpose", failure(results).getMessage());
    Map<String, String> published = published(results);
    assertEquals("2", published.get("windows"));
    assertWindowsClosed(published);
    assertDeleted(published.get("username"));
  }

  @Test
  void shouldPassPreconditionsToSessionUser() {
    EngineExecutionResults results = run(PreconditionsScenario.class);

    results.testEvents().assertStatistics(stats -> stats.succeeded(1));
    Map<String, String> published = published(results);
    assertEquals("1", published.get("friends"));
    assertDeleted(published.get("username"));
    assertDeleted(published.get("friend"));
  }

  @Test
  void shouldOpenGuestSessionWithoutUser() {
    EngineExecutionResults results = run(GuestScenario.class);

    results.testEvents().assertStatistics(stats -> stats.succeeded(1));
    Map<String, String> published = published(results);
    assertEquals("1", published.get("windows"));
    assertWindowsClosed(published);
  }

  @Test
  void shouldTurnGuestIntoUserSessionOnLogin() {
    EngineExecutionResults results = run(GuestLoginScenario.class);

    results.testEvents().assertStatistics(stats -> stats.succeeded(1));
    Map<String, String> published = published(results);
    assertEquals(published.get("loggedIn"), published.get("sessionUser"));
    assertDeleted(published.get("loggedIn"));
  }

  @Test
  void shouldKeepSessionsIndependent() {
    EngineExecutionResults results = run(TwoSessionsScenario.class);

    results.testEvents().assertStatistics(stats -> stats.succeeded(1));
    Map<String, String> published = published(results);
    assertEquals("2", published.get("windows"));
    assertNotEquals(published.get("first"), published.get("second"));
    assertWindowsClosed(published);
    assertDeleted(published.get("first"));
    assertDeleted(published.get("second"));
  }

  @Test
  void shouldLogInWhenUserAnnotationComesFirst() {
    EngineExecutionResults results = run(UserAnnotationFirstScenario.class);

    results.testEvents().assertStatistics(stats -> stats.succeeded(1));
    assertDeleted(published(results).get("username"));
  }

  @Test
  void shouldSaveTraceOfEverySessionWhenTestFails() {
    Instant start = Instant.now();

    run(FailingGuestsScenario.class).testEvents().assertStatistics(stats -> stats.failed(1));

    assertAll(
        () -> assertTrue(traceSavedSince(start, FailingGuestsScenario.class,
            "shouldFailWithTwoGuests", "first"), "Trace of session first is not saved"),
        () -> assertTrue(traceSavedSince(start, FailingGuestsScenario.class,
            "shouldFailWithTwoGuests", "second"), "Trace of session second is not saved"));
  }

  @Test
  void shouldNotSaveTraceWhenTestPasses() throws IOException {
    Instant start = Instant.now();

    run(PassingGuestScenario.class).testEvents().assertStatistics(stats -> stats.succeeded(1));

    assertFalse(traceSavedSince(start, PassingGuestScenario.class, "shouldPassWithGuest", "guest"),
        "Trace of session guest is saved although the test passed");
  }

  @Test
  void shouldRejectUserSessionWithoutUser() {
    assertRejected(run(UserSessionWithoutUserScenario.class));
  }

  @Test
  void shouldRejectGuestSessionWithUser() {
    assertRejected(run(GuestSessionWithUserScenario.class));
  }

  @Test
  void shouldNotSupportUserSessionWithoutSessionAnnotation() {
    assertNotSupported(run(NoSessionAnnotationScenario.class));
  }

  @Test
  void shouldNotSupportParameterOfOtherType() {
    assertNotSupported(run(WrongTypeScenario.class));
  }

  @Test
  void shouldNotSupportParameterOfLifecycleMethod() {
    assertNotSupported(run(LifecycleParameterScenario.class));
  }

  private static void assertRejected(EngineExecutionResults results) {
    results.testEvents().assertStatistics(stats -> stats.failed(1));
    Throwable failure = failure(results);
    assertInstanceOf(ExtensionConfigurationException.class, failure);
    assertTrue(failure.getMessage()
            .endsWith("must be either @Session @User UserSession or @Session GuestSession"),
        failure.getMessage());
    assertTrue(published(results).isEmpty(), "The test body ran although its session was invalid");
  }

  private static void assertNotSupported(EngineExecutionResults results) {
    results.testEvents().assertStatistics(stats -> stats.failed(1));
    Throwable failure = failure(results);
    assertInstanceOf(ParameterResolutionException.class, failure);
    assertTrue(failure.getMessage().startsWith("No ParameterResolver registered"),
        failure.getMessage());
  }

  private static boolean traceSavedSince(Instant start, Class<?> scenario, String method,
      String session) throws IOException {
    Path trace = Path.of("build", "traces", scenario.getName(), method, session, "trace.zip");
    return Files.exists(trace)
        && !Files.getLastModifiedTime(trace).toInstant().isBefore(start.truncatedTo(SECONDS));
  }

  private static EngineExecutionResults run(Class<?> scenario) {
    ExecutorService freshThread = Executors.newSingleThreadExecutor();
    try {
      return freshThread.submit(() -> EngineTestKit.engine("junit-jupiter")
              .configurationParameter("junit.jupiter.execution.parallel.enabled", "false")
              .selectors(selectClass(scenario))
              .execute())
          .get(SCENARIO_TIMEOUT.toSeconds(), TimeUnit.SECONDS);
    } catch (InterruptedException | ExecutionException | TimeoutException e) {
      throw new IllegalStateException(
          "Scenario " + scenario.getSimpleName() + " did not finish in " + SCENARIO_TIMEOUT, e);
    } finally {
      freshThread.shutdownNow();
    }
  }

  private static Map<String, String> published(EngineExecutionResults results) {
    return results.allEvents().reportingEntryPublished().stream()
        .flatMap(event -> event.getRequiredPayload(ReportEntry.class).getKeyValuePairs().entrySet()
            .stream())
        .collect(Collectors.toMap(Map.Entry::getKey, Map.Entry::getValue));
  }

  private static Throwable failure(EngineExecutionResults results) {
    return results.testEvents().failed().stream()
        .findFirst()
        .flatMap(event -> event.getRequiredPayload(TestExecutionResult.class).getThrowable())
        .orElseThrow(() -> new AssertionError("The scenario has no failed test with a throwable"));
  }

  private static void assertWindowsClosed(Map<String, String> published) {
    assertAll(
        () -> assertEquals(published.get("browser"), published.get("browserAfterTest"),
            "The windows were counted in another browser after the test"),
        () -> assertEquals("0", published.get("windowsAfterTest"),
            "Session windows are left open after the test"));
  }

  private static void assertDeleted(String username) {
    assertAll(
        () -> assertTrue(AuthAccount.find(username).isEmpty(),
            "User " + username + " is left in rangiffler-auth"),
        () -> assertTrue(Profile.find(username).isEmpty(),
            "Profile of " + username + " is left in rangiffler-api"));
  }

  private static Map<String, String> windows(Browser browser) {
    return Map.of(
        "browser", String.valueOf(System.identityHashCode(browser)),
        "windows", String.valueOf(browser.contexts().size()));
  }

  private static void publishWindowsAfterTest(Browser browser, TestReporter reporter) {
    reporter.publishEntry(Map.of(
        "browserAfterTest", String.valueOf(System.identityHashCode(browser)),
        "windowsAfterTest", String.valueOf(browser.contexts().size())));
  }

  @ProbeTarget
  class LoggedInScenario {

    @Test
    void shouldPublishSessionUser(@Session @User UserSession bob, Browser browser,
        TestReporter reporter) {
      bob.mainPage().checkThatAuthorized();
      reporter.publishEntry(windows(browser));
      reporter.publishEntry(Map.of(
          "username", bob.user().username(),
          "authExists", String.valueOf(AuthAccount.find(bob.user().username()).isPresent())));
    }

    @AfterAll
    static void publishWindows(Browser browser, TestReporter reporter) {
      publishWindowsAfterTest(browser, reporter);
    }
  }

  @ProbeTarget
  class FailingScenario {

    @Test
    void shouldFailAfterPublishingSessions(@Session @User UserSession bob,
        @Session GuestSession guest, Browser browser, TestReporter reporter) {
      guest.landing().open();
      reporter.publishEntry(windows(browser));
      reporter.publishEntry("username", bob.user().username());
      fail("The scenario fails on purpose");
    }

    @AfterAll
    static void publishWindows(Browser browser, TestReporter reporter) {
      publishWindowsAfterTest(browser, reporter);
    }
  }

  @ProbeTarget
  class PreconditionsScenario {

    @Test
    void shouldPublishFriendOfSessionUser(@Session @User(friends = 1) UserSession bob,
        TestReporter reporter) {
      reporter.publishEntry(Map.of(
          "username", bob.user().username(),
          "friends", String.valueOf(bob.user().friends().size()),
          "friend", bob.user().friends().getFirst().username()));
    }
  }

  @ProbeTarget
  class GuestScenario {

    @Test
    void shouldOpenLandingInGuestSession(@Session GuestSession guest, Browser browser,
        TestReporter reporter) {
      guest.landing().open();
      reporter.publishEntry(windows(browser));
    }

    @AfterAll
    static void publishWindows(Browser browser, TestReporter reporter) {
      publishWindowsAfterTest(browser, reporter);
    }
  }

  @ProbeTarget
  class GuestLoginScenario {

    @Test
    void shouldPublishUserOfLoggedInGuest(@User TestUser alice, @Session GuestSession guest,
        TestReporter reporter) {
      UserSession session = guest.login(alice);
      session.mainPage().checkThatAuthorized();
      reporter.publishEntry(Map.of(
          "loggedIn", alice.username(),
          "sessionUser", session.user().username()));
    }
  }

  @ProbeTarget
  class TwoSessionsScenario {

    @Test
    void shouldKeepSecondSessionAfterLogoutInFirst(@Session @User UserSession bob,
        @Session @User UserSession carol, Browser browser, TestReporter reporter) {
      reporter.publishEntry(windows(browser));
      reporter.publishEntry(Map.of(
          "first", bob.user().username(),
          "second", carol.user().username()));
      bob.mainPage().header().clickLogout();
      carol.mainPage().open().checkThatAuthorized();
    }

    @AfterAll
    static void publishWindows(Browser browser, TestReporter reporter) {
      publishWindowsAfterTest(browser, reporter);
    }
  }

  @ProbeTarget
  class UserAnnotationFirstScenario {

    @Test
    void shouldPublishSessionUser(@User @Session UserSession bob, TestReporter reporter) {
      bob.mainPage().checkThatAuthorized();
      reporter.publishEntry("username", bob.user().username());
    }
  }

  @ProbeTarget
  class FailingGuestsScenario {

    @Test
    void shouldFailWithTwoGuests(@Session GuestSession first, @Session GuestSession second) {
      fail("The scenario fails on purpose");
    }
  }

  @ProbeTarget
  class PassingGuestScenario {

    @Test
    void shouldPassWithGuest(@Session GuestSession guest) {
    }
  }

  @ProbeTarget
  class UserSessionWithoutUserScenario {

    @Test
    void shouldNotRun(@Session UserSession bob, TestReporter reporter) {
      reporter.publishEntry("ran", "true");
    }
  }

  @ProbeTarget
  class GuestSessionWithUserScenario {

    @Test
    void shouldNotRun(@Session @User GuestSession guest, TestReporter reporter) {
      reporter.publishEntry("ran", "true");
    }
  }

  @ProbeTarget
  class NoSessionAnnotationScenario {

    @Test
    void shouldNotRun(@User UserSession bob) {
    }
  }

  @ProbeTarget
  class WrongTypeScenario {

    @Test
    void shouldNotRun(@Session String name) {
    }
  }

  @ProbeTarget
  class LifecycleParameterScenario {

    @BeforeEach
    void setUp(@Session GuestSession guest) {
    }

    @Test
    void shouldNotRun() {
    }
  }
}
