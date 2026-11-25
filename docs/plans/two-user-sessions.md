# Сессии для нескольких пользователей в одном тесте

Документ описывает, как в `rfr-e2e` устроены отдельные окна браузера для второго и следующих
пользователей, и почему решение выглядит именно так.

## Задача

Тест должен уметь работать сразу с несколькими независимыми окнами: в каждом свой
`BrowserContext`, свои cookies и свой набор Page Object. Окно может быть открыто уже вошедшим
пользователем или гостем. Вход выполняется только через UI.

## Как это выглядит в тесте

```java
@Test
void shouldDoSomething(
    @User TestUser alice, LandingPage landingPage,
    @Session @User(friends = 1) UserSession bob,
    @Session GuestSession guest) {
  UserSession friend = guest.login(bob.user().friends().getFirst());
  friend.mainPage().sidebar().clickPeople().table().checkPeople(bob.user().username());
  bob.mainPage().sidebar().clickPeople().table().checkPeople(friend.user().username());
}
```

| Параметр | Разметка | Что получает тест |
|---|---|---|
| `alice` | `@User TestUser` | только данные; работает в основном окне через `LandingPage`, как раньше |
| `bob` | `@Session @User(...) UserSession` | отдельное окно, пользователь создан и уже вошёл |
| `guest` | `@Session GuestSession` | отдельное окно без пользователя |

| Тип | Методы |
|---|---|
| `UserSession` | `user()` возвращает `TestUser`, `mainPage()` возвращает `MainPage` этой сессии |
| `GuestSession` | `landing()` возвращает `LandingPage` этой сессии, `login(TestUser)` возвращает `UserSession` |

`mainPage()` и `landing()` никуда не переходят: они отдают Page Object окна в его текущем
состоянии. Остальные страницы достигаются обычной навигацией.

## Принятые решения

1. **Два типа вместо одного с `Optional`.** Автор теста заранее знает, есть ли у окна пользователь.
   Один тип с `Optional<TestUser> user()` дал бы метод `mainPage()`, который у гостя падает во
   время выполнения. С двумя типами ошибку ловит компилятор.
2. **`GuestSession.login(...)` возвращает `UserSession`.** Пользователь, созданный как связь
   (`alice.friends().getFirst()`), не является параметром, и повесить на него аннотацию нельзя. Гость
   входит таким пользователем и получает тот же тип, что и `bob`.
3. **Маркер `@Session` плюс существующий `@User`.** `@Session` говорит «нужно отдельное окно»,
   `@User` описывает пользователя теми же атрибутами, что и для `TestUser`. Новая аннотация с
   вложенным пользователем не нужна.
4. **Пользователя создаёт только `UserExtension`.** Он создаёт фикстуру для каждого параметра с
   `@User` типа `TestUser` или `UserSession`. `SessionExtension` ничего не создаёт в базе: он берёт
   готового пользователя через `UserExtension.user(context, parameterIndex)`. Этим же методом
   пользуется `resolveParameter` самого `UserExtension`.
5. **Порядок расширений задаёт `@Session`.** Аннотация подключает
   `@ExtendWith({UserExtension.class, SessionExtension.class})`, поэтому пользователь создаётся
   раньше, чем сессия в него входит, при любом порядке аннотаций на параметре.
6. **Основное окно не меняется.** Playwright по-прежнему создаёт его сам, существующие тесты и
   `@WebTest` не тронуты.
7. **Таймауты, трейс и скриншот вынесены в `ContextRecorder`.** Им пользуются `BrowserExtension`,
   `TraceExtension` и фикстура сессии, поэтому любое окно настраивается и оставляет артефакты
   одинаково.
8. **Пакеты.** Типы сессий лежат в `session`, фикстуры в `session.fixture`. В пакет `page` их класть
   нельзя: `PagesExtension` разрешает любой параметр оттуда, и на один параметр претендовали бы
   два расширения.
9. **Имена параметров в байт-коде.** В `rfr-e2e/build.gradle` включён флаг компилятора
   `-parameters`, чтобы артефакты назывались `bob` и `guest`, а не `arg0` и `arg1`.

## Архитектура

```
jupiter/annotation/Session            маркер параметра, подключает UserExtension и SessionExtension
jupiter/extension/SessionExtension    жизненный цикл сессий в JUnit
jupiter/extension/UserExtension       создаёт пользователей, отдаёт их по индексу параметра
session/GuestSession                  окно без пользователя, параметр теста
session/UserSession                   окно вошедшего пользователя, параметр теста
session/ContextRecorder               таймауты, трейс, скриншот для одного BrowserContext
session/fixture/SessionFixture        интерфейс: create, session, report, close
session/fixture/GuestSessionFixture   владеет BrowserContext, Page и инжектором Guice
session/fixture/UserSessionFixture    оборачивает гостевую фикстуру и входит пользователем
```

- `GuestSessionFixture` создаёт контекст в браузере текущего потока с теми же настройками, что
  у основного окна (`BrowserOptions.contextOptions()`), и собирает отдельный инжектор Guice,
  привязанный к странице этого контекста. Page Object остаются `@Singleton`, но теперь в пределах
  одной сессии.
- `UserSessionFixture` — декоратор над гостевой фикстурой: открывает окно и входит через
  `GuestSession.login(...)`, который заканчивается `checkAuthorized()`.
- `SessionExtension` повторяет форму `UserExtension`: в `beforeEach` кладёт фикстуру в store и
  только потом создаёт, `resolveParameter` только достаёт готовую сессию.

## Ход одного теста

1. `UserExtension.beforeEach` создаёт пользователей для всех параметров с `@User`.
2. `SessionExtension.beforeEach` для каждого параметра с `@Session` кладёт фикстуру в store и
   создаёт её. Для `UserSession` это включает вход через UI.
3. Выполняется тело теста.
4. `SessionExtension.afterEach` вызывает `report` у каждой сессии: при падении прикладывает к Allure
   скриншот и трейс, иначе останавливает трейс без сохранения.
5. Store закрывает фикстуры в порядке, обратном созданию: сначала контексты сессий, затем
   пользователи.

Если `create()` падает на любом шаге, `afterEach` и закрытие store всё равно выполняются:
пользователь удаляется, а неудачный вход оставляет скриншот и трейс.

## Артефакты при падении

| Окно | Трейс | Вложения в Allure |
|---|---|---|
| основное | `build/traces/<класс>/<метод>/trace.zip` | `Screenshot on failure`, `trace.zip` |
| сессия `bob` | `build/traces/<класс>/<метод>/bob/trace.zip` | `Screenshot on failure of bob`, `trace.zip of bob` |

## Ошибки разметки

`@Session UserSession` без `@User` и `@Session @User GuestSession` останавливают тест в
`beforeEach` с сообщением
`Parameter bob of shouldDoSomething must be either @Session @User UserSession or @Session GuestSession`.

## Известные ограничения

- Основное окно открывается и в тех тестах, которые работают только с сессиями.
- Шаги разных сессий идут в Allure подряд без пометки, чьё это окно. Отдельным шагом выделен
  только вход: `Log in as <username> in a separate session`.
- Цепочка входа всё ещё продублирована в `FriendsTest.login` и `People.open`.
