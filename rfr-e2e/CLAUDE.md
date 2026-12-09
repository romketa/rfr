## rfr-e2e

- No comments or Javadoc in `rfr-e2e` code (Java, Gradle, SQL, properties): names and `@Step` carry the meaning.
- New classes go into the existing packages.
- Tests log in only through the UI; never inject tokens into localStorage.
- Every text of the UI that a test or a page object checks (notifications, error and success messages, button labels
  compared in a check) is an enum constant next to its page: `Notification`, `LoginMessage`, `RegisterMessage`,
  `ProfileMessage`, `PeopleAction`. A test never passes such a text as a string literal, and a page method never
  compares against one: the method takes the enum (`checkThatMessage(Notification.INVITATION_SENT)`) or uses its constant
  inside. The enum returns the text from `toString()`, so the Allure step still shows what the user sees. Two kinds of
  strings stay literals: the accessible names and texts inside locators, and the values a test generates or types
  itself (usernames, search queries, profile fields).
- Walking through a scenario with Playwright MCP is not running the test. Success is confirmed by a JUnit run through Gradle.
- Test data is created and deleted by fixtures (`@User`), never by broad `DELETE`/`TRUNCATE`. A user created through the UI is
  deleted by username in `@AfterEach` (`UserRecords.delete`).
- A JUnit extension that provides test data or a browser session follows the `UserExtension` shape:
  - `beforeEach` finds the annotated parameters of the test method, puts an `AutoCloseable` fixture into the store
    (keyed by the parameter) and only then creates the data, so the store cleans up even when creation fails;
  - `supportsParameter` only checks that the parameter has the annotation and the expected type, using the same check
    as `beforeEach`. The only exception is `UserExtension`: its `beforeEach` also creates the user of a
    `@User UserSession` parameter, while `supportsParameter` accepts `TestUser` alone, because the session parameter
    is resolved by `SessionExtension`;
  - `resolveParameter` only takes the fixture from the store and returns its data; it never creates anything.
- Only `UserExtension` creates users. Any other extension that needs the user of a parameter takes it with
  `UserExtension.user(context, parameterIndex)` and never builds a `UserFixture` itself.
- A separate browser window for another user is a test parameter marked with `@Session`:
  `@Session @User(...) UserSession` is a window where the created user is already logged in, `@Session GuestSession`
  is a window without a user, and `guest.login(testUser)` turns it into a `UserSession`. Any other combination fails
  in `beforeEach`. A plain `@User TestUser` keeps working in the main window through the page parameters.
- `@Session` registers `UserExtension` before `SessionExtension`; keep that order, because the session logs in with
  the user that `UserExtension` has already created, and the store then closes the window before it deletes the user.
- Session types live in `session`, their fixtures in `session/fixture`. Never put a test parameter type that is not a
  page into `page`: `PagesExtension` resolves every parameter from that package, so two extensions would claim it.
- Timeouts, tracing and the failure screenshot of any `BrowserContext` go through `ContextRecorder`, for the main
  window and for sessions alike; do not configure or record a context anywhere else.
- `rfr-e2e/build.gradle` compiles with `-parameters`: the trace directory of a session is named after its test
  parameter, while its Allure attachments carry the position of the parameter (`Playwright trace (session N)`).
- An implementation of `SuiteExtension` is registered only globally: its class name goes into
  `src/test/resources/META-INF/services/org.junit.jupiter.api.extension.Extension` (autodetection is on in
  `junit-platform.properties`). Never register it with `@ExtendWith` or `@RegisterExtension` (the only exception is a
  `@ProbeTarget` in `jupiter/probe`: a probe runs EngineTestKit without autodetection and puts only the extension under
  test on its target, so the other global extensions never touch the real stand), and never list the
  `SuiteExtension` interface itself: a partial registration breaks the once-per-run semantics of `beforeSuite`/`afterSuite`,
  and the interface has no constructor for `ServiceLoader`, so no test in the module starts.
- The order of the lines in that services file is the order in which the extensions run, and Jupiter stops calling
  `BeforeAllCallback`s of a class at the first one that throws. `AllureEnvironmentExtension` stays first, so its
  `SuiteRun` exists and `afterSuite` writes `environment.properties` even when a later `beforeSuite` fails;
  `StandReadinessExtension` stays above `StandSchemaExtension`, because the schema check needs MySQL to be up.
