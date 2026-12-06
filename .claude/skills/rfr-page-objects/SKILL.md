---
name: rfr-page-objects
description: How to write and change Page Objects and page components for the Playwright Java e2e tests in rfr-e2e. Use this skill whenever a page object, page component, locator, screen, form or "PO" is created or edited, whenever a new e2e/UI test needs a page that does not exist yet, and whenever existing page classes are reviewed or refactored, even if the user only says "add a page", "write a test for the people page" or "fix the locator".
---

# Page Objects in rfr-e2e

Page Objects live in `rfr-e2e/src/test/java/io/student/rangiffler/page`, reusable pieces of a page in
`page/component`. Tests chain page methods and never touch `Page` or locators directly, so every rule below
exists to keep that chain readable and to make a failure point at one method.

Copy the structure from the templates instead of inventing one:
- `templates/ExamplePage.java` is a full page: URL constant, locators, `open`, action methods, check methods.
- `templates/ExampleComponent.java` is a reusable fragment (header, table row, dialog) that pages compose.

A component class is named with the `Component` suffix (`HeaderComponent`, `PeopleRowComponent`).

## Rules and why they exist

**`final` classes, composition instead of inheritance.** A page is a leaf: nothing extends it, so declare it
`final`. Shared behaviour (the app header, a search box, a confirmation dialog) is a component class the page holds
as a field and exposes through a method such as `header()`. An inheritance tree (`BasePage` with abstract hooks and the
like) couples every page to one abstract contract and hides which page a locator belongs to; a component makes the
reuse explicit and testable on its own.

**One user action is one method.** An action is what the user does in one go on the page: fill a form, click a
button, follow a link, pick a value. So a page has `fillLoginForm(username, password)`, `clickSignIn()`,
`clickRegister()`, and a test chains them: `.fillRegistrationForm(u, p).clickSignUp().checkThatSuccessMessage()`. Two
granularities are wrong. Finer (`setUsername`, `setPassword`) moves the form logic into the test and floods the
report. Coarser (`register(u, p)` that fills and submits) hides the click inside the fill, so a failure report says
"register" instead of which action broke, and the test cannot assert anything between the two (a validation message
before submit, a disabled button). A whole form is still one action because the user fills it as a unit and the fields
only make sense together. Action methods return the page the user lands on (`this` or a new page object) so tests read
as a chain; name them by the verb and the control: `fill<Form>Form`, `click<Button>`, `select<Field>`.

**Check methods contain only checks.** A method whose name starts with `checkThat` asserts and returns `this`; it never
clicks, fills, navigates or waits for something else to happen. Mixing an action into a check makes the Allure step
lie about what failed. Use Playwright assertions (`PlaywrightAssertions.assertThat(locator).isVisible()`,
`hasText`, `hasURL`...) because they retry until the timeout from `Config.actionTimeoutMs()` and so absorb rendering
delays; use JUnit assertions only for state Playwright cannot assert on (for example a value read from
`localStorage`) and explain the exception in a comment.

**No "page loaded" checks.** Do not write `checkThatPageLoaded`, `waitForLoad` or similar methods. Playwright actions
wait for their target to be actionable and web-first assertions retry until the timeout, so the first real action or
check on a page already waits for it; a separate readiness check adds a step that asserts nothing the test is about and
doubles the wait on failure. Every `checkThat*` method asserts a business outcome (a message, a value, a row, a URL).

**Every public action and check method has `@Step` with its parameters in the text.** Allure is the only place where a
failed run is read, so each step names what it did and with what: `@Step("Register user {username}")`,
`@Step("Open photo of {country}")`. Leave secrets (passwords, tokens) out of the step text. A plain accessor that
returns a composed component (`header()`) does nothing in the browser and gets no `@Step`: an empty step only hides
the real ones.

**The page URL is `public static final String URL`.** Built from `Config.frontUrl()` or `Config.authUrl()` so the
stand can be switched with a property or an environment variable. `open()` navigates to `URL` and returns `this`.

**Guice creates pages, code never calls `new` on one.** A page and a page-wide component (header, sidebar) is a
`@Singleton` with an `@Inject` constructor; `PagesExtension` (part of `@WebTest`) builds one injector per test around
the Playwright `Page`, so every page exists once per test. A test declares the page it starts from as a parameter
(`LandingPage landingPage`) instead of `Page`. A page reached by navigation is declared as a
`private final Provider<MainPage> mainPage` field and returned with `mainPage.get()`: pages refer to
each other in a circle (`LoginPage` -> `MainPage` -> `HeaderComponent` -> `LandingPage` -> `LoginPage`), and a `Provider`
is how constructor injection breaks it. A component the page owns is injected directly (`HeaderComponent header`). A component
that stands for one of many elements (a table row, a photo card) is a singleton too, so it keeps no username or
description: every method takes that value as its first parameter (`row().clickAccept(username)`,
`photo().checkThatLikes(description, 1)`) and builds the element locator from it in a private method.

**The constructor only assigns fields.** It takes `Page` and the injected pages, providers and components, and its
body is `this.page = page` plus the initialisation of the `private final` fields. It never navigates, waits, asserts or
changes browser settings, because Guice creates a page object before the test has opened that page (`clickSignIn()`
returns `MainPage` before the redirect finishes) and because a constructor with side effects cannot be chained
or reported as a step. Opening belongs to `open()`.

**Locators are `private final` fields initialised in the constructor**, named after what the user sees
(`loginButton`, `successMessage`). Prefer role and label based locators (`getByRole`, `getByLabel`); fall back
to ids or css only when the markup gives no accessible name (the Thymeleaf auth pages, for instance). Inside a
component, derive every locator from the component root (`page.getByRole(AriaRole.BANNER)` for the header) because the
same button or link usually appears elsewhere on the page and an unscoped locator fails strict mode.

**A card or a list row is found by its role and a text only it has; its controls are found only inside it.** The root
is the role every such element shares, narrowed by a text unique to one of them:
`page.getByRole(AriaRole.ARTICLE).filter(new Locator.FilterOptions().setHasText(description))` for a photo card, the
`people-row` test id filtered by the exact username for a people row. Buttons and texts of the element are looked up
from that root by role and exact name (`root.getByRole(AriaRole.BUTTON, ...setName("like").setExact(true))`), never
from the page: a feed of seven cards has seven `like` buttons, and a page-level locator fails strict mode. Never pick
an element by position with `nth()`, `first()` or `last()`: the order changes with sorting, filtering and paging, so
a positional locator silently acts on another card instead of failing. When the markup gives the element no role or
name to search by, add them to the frontend (`role`, `aria-labelledby`, `data-test-id`) instead of falling back to
position. Before relying on such a locator, check in an accessibility snapshot of a full list that it matches exactly
one element per card.

**A page object knows nothing about the transport.** A page describes what the user sees and does, so it must read the
same whether the frontend talks to the backend over GraphQL, REST or anything else. Nothing in `page` or
`page/component` refers to the network layer: no `page.route`, `waitForResponse`, `waitForRequest`, `onRequest` or
`onResponse`, no `APIRequestContext`, no `Request`, `Response` or `Route` types, no GraphQL operation names
(`GetUser`, `FriendshipAction`), queries, endpoints (`/graphql`, `Config.apiUrl()`), HTTP statuses, headers or tokens,
and no method or step named after them (`waitForGetFeed`, `checkThatFriendshipRequestSent`). Wait for the result the user
sees instead: a web-first assertion on a row, a message or a counter already retries until the response has been
rendered. A page that waits for a request breaks when the backend is split into services or the frontend changes its
client, although nothing changed for the user. The only URLs a page holds are the ones the user navigates to (`URL`).

## Checklist before finishing

- Class is `final`, no `extends`, reusable parts are components held in fields.
- Class is `@Singleton` with an `@Inject` constructor that only assigns `private final` fields.
- No `new` on a page or a component anywhere: other pages are `Provider<SomePage>` fields, components are injected.
- `public static final String URL` present, `open()` uses it.
- Each action method is one user action (fill a form, click a control) and returns a page object.
- Each `checkThat*` method only asserts, with Playwright assertions, and returns `this`.
- A card or a row is located by role and unique text, its controls only inside it; no `nth()`, `first()` or `last()`.
- No `checkThatPageLoaded`-style methods; checks assert business outcomes only.
- Nothing about the transport: no routes, request or response waits, operation names, endpoints, statuses or tokens.
- Every public action and check method has `@Step` with parameters, no secrets in the text; component accessors have none.
- Test code calls only page object methods and takes its first page as a parameter; `Page` does not appear in tests.

## Example chain in a test

```java
landingPage
    .open()
    .clickRegister()
    .fillRegistrationForm(username, password)
    .clickSignUp()
    .checkThatSuccessMessage();
```
