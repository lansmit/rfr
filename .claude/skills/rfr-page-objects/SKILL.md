---
name: rfr-page-objects
description: Создание и изменение Page Object / компонентов страниц для UI-тестов rfr-e2e (Playwright Java + Allure). Использовать, когда нужно написать новый PO, добавить в PO методы или локаторы, вынести общий кусок UI в компонент, или когда UI-тест требует страницы, которой ещё нет.
---

# Page Object в rfr-e2e

Пакеты: страницы — `io.student.rangiffler.page`, переиспользуемые куски UI (хедер, сайдбар, диалоги, формы, встречающиеся на нескольких страницах) — `io.student.rangiffler.page.component`. Адреса стенда берутся только из `io.student.rangiffler.config.TestConfig`.

## Правила

Действуют всегда, если пользователь явно не сказал иначе.

1. **Класс `final`.** Никаких базовых классов страниц и `extends`.
2. **Композиция вместо наследования.** Общая функциональность — отдельный компонент в `page.component` (тоже `final`), страница держит его в `private final` поле и отдаёт геттером (`header()`). Компонент находит свой корневой `Locator` в конструкторе и ищет элементы внутри него.
3. **Конструктор принимает только `Page`** — и у страниц, и у компонентов. Внутри — только присвоение `page` и инициализация `private final` полей (локаторы, компоненты). Никакой навигации, ожиданий, проверок и других вызовов, взаимодействующих со страницей. Исключение — компонент одного элемента списка (строка таблицы, карточка): он принимает свой корневой `Locator`, который строит родительский компонент, и ключ элемента для текста шагов (`PeopleTable.row(username)` → `new PeopleRow(rowLocator, username)`, в шаге `{this.username}`); `Page` берёт через `self.page()`.4. **URL — `public static final String URL`** для каждой страницы, у которой есть свой адрес: `TestConfig.frontUrl() + "/my-travels"`, `TestConfig.authUrl() + "/register"`. Используется в `open()` и в проверке URL, если адрес сам по себе предмет теста (например, редирект после логина).
5. **Методы проверки содержат только проверки.** Никаких `click`, `fill`, `navigate` и прочих действий внутри `check*`. Если для проверки нужно действие — это два метода, тест вызывает их по очереди.
6. **Методы действий не содержат проверок.** Playwright сам ждёт элемент перед действием, явные ожидания и `assertThat` в действиях не нужны.
7. **Одно бизнес-действие — один метод, и имя называет это действие.** Заполнение формы — один метод со всеми полями формы в параметрах, а не `setUsername` + `setPassword` + `setPasswordSubmit`. Из имени должно быть понятно, какая это форма: `fillRegistrationForm(...)`, `fillLoginForm(...)`, `fillProfileForm(...)`, а не обезличенные `fillForm()` / `submit()` / `clickButton()`. Отправка формы — отдельный метод (`submitRegistrationForm()`), чтобы негативные тесты могли заполнить форму с ошибкой и проверить результат. Если в тестах форма всегда заполняется и отправляется вместе, допустим дополнительный метод-сценарий с бизнес-именем (`login(...)`, `register(...)`), собранный из fill- и submit-методов.
8. **`@Step` на каждом публичном методе** (кроме конструктора и геттеров компонентов), с параметрами в тексте шага: `@Step("Fill registration form: username={username}, password={password}")`. Логируются все параметры с тестовыми данными (строки, числа, модели), включая пароли. Не логируются `Page` и `Locator` — в отчёте от них только `toString()` вида `PageImpl@1a2b3c`.
9. **Проверки — только через Playwright assertions** (`com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat`): `isVisible()`, `hasText()`, `hasValue()`, `hasURL()`, `hasCount()`, `isDisabled()` и т.д. Они ретраят до таймаута. Нельзя: `locator.isVisible()` / `textContent()` / `inputValue()` + JUnit `assertEquals`/`assertTrue`. Единственное исключение из JUnit — `Assertions.assertAll` из правила 17: он только группирует Playwright assertions.
10. **Никаких `checkThatPageLoaded()` / `checkPageLoaded()`** и других проверок «страница загрузилась». Playwright использует web-first assertions и auto-waiting: каждое действие ждёт, пока элемент станет видимым и доступным, каждая проверка ретраит до таймаута. Отдельная проверка загрузки ничего не добавляет — следующее действие или проверка и так дождутся нужного элемента или упадут с понятной ошибкой про конкретный элемент. Проверять нужно то, что важно для теста (результат действия, данные на странице), а не «что страница открылась».
11. **Fluent API.** Метод, оставляющий пользователя на той же странице, возвращает `this`; метод, уводящий на другую страницу, возвращает её новый PO.
12. **Действие, после которого возможен уход со страницы, ждёт подтверждения** *(добавлено)*. Если приложение показывает уведомление об успехе (`Snackbar`, тексты в `Notification`), PO-метод только нажимает кнопку, а тест ждёт уведомление (`checkNotification(...)`) — оно появляется после ответа сервера. Если уведомления нет, а тест после действия может перезагрузить страницу или перейти на другую, метод ждёт ответ: `page.waitForResponse(<ожидание из network/>, button::click)`. Иначе навигация оборвёт запрос, который ещё выполняется. Ожидание берётся из `network/` по бизнес-имени (правило 16) и узнаёт запрос однозначно. Правило 6 это не нарушает: элементы Playwright ждёт сам, а сеть — нет. Если в каком-то сценарии запрос не уходит (например, его блокирует клиентская валидация), для него нужен отдельный метод без ожидания. Ожидание, которое нужно только конкретному тесту, а не самому действию, живёт в тесте, а не в PO: `new AwaitedGqlOperation(page, "GetFeed", myTravelsPage::reload).await()`. Так тест ждёт ответ после перезагрузки, чтобы проверять загруженные данные. В PO ожидание остаётся там, где без него оборвётся запрос (`saveProfile`), или там, где PO сохраняет ответ для своей проверки (`PeoplePage` → `checkNoPeople`, правило 9 `rfr-test-review`).
13. **Сохранение проверяется после перезагрузки** *(добавлено)*. Значение в форме сразу после сохранения — это состояние страницы, а не данные сервера. Тест перезагружает страницу и проверяет значения после этого.
14. **Проверка должна отличать правильное значение от любого другого** *(добавлено)*. Сравнивать с точным ожидаемым значением, а не с префиксом, признаком «не пусто» или «элемент есть». Например, `src` загруженной картинки сравнивается с data URL этого файла, а не с началом `data:image/`, которое совпадёт с любой картинкой.
15. **Локаторы ленивые** *(добавлено)*. Элемент ищется только при действии или проверке, поэтому элементы, которые появятся позже (уведомления, ошибки валидации), тоже объявляются полями в конструкторе. В методе собирается только локатор, который зависит от его параметра.
16. **PO не знает транспорта** *(добавлено)*. В `page/` нет ничего, что зависит от того, REST у приложения или GraphQL: адресов эндпоинтов, имён операций, `request().postData()`, разбора тела ответа (`text()`, JSON), `page.route(...)`. Нельзя: `response -> response.url().endsWith("/graphql")`. Это знание живёт в `io.student.rangiffler.network`: он отдаёт ожидания ответа и проверки его содержимого с бизнес-именами («профиль сохранён», «список друзей загружен без ошибок и пуст»), а PO их вызывает и передаёт туда полученный `Response`. При смене транспорта меняется только `network/`. Как узнавать запросы текущего API — в `rfr-gql-client/CLAUDE.md`.
17. **Больше одной проверки в методе — `assertAll`** *(добавлено)*. Если в методе больше одного `assertThat`, их оборачивают в `org.junit.jupiter.api.Assertions.assertAll`, каждую в свою лямбду. Без него метод падает на первой проверке, и остальные расхождения в отчёт не попадают. `assertAll` выполняет все лямбды и показывает все падения разом. Каждая Playwright assertion внутри так же ждёт до своего таймаута. Если проверки пишутся в цикле по данным, лямбды собираются в `List<Executable>`, и он передаётся в `assertAll(Collection)`. Внутри `assertAll` — только Playwright assertions, без действий (правило 5). Первый аргумент `assertAll` — заголовок: одно предложение без точки, которое называет бизнес-сущность и её конкретный экземпляр из параметров метода или полей компонента (`"Row of " + username + " does not match status " + status`), а не `"Checks failed"` и не перечень локаторов. Assertions Playwright не принимают своё сообщение, поэтому только заголовок говорит в отчёте, что сломано с точки зрения бизнеса.

    ```java
    @Step("Check profile: firstname={firstname}, surname={surname}")
    public ProfilePage checkProfile(String firstname, String surname) {
      assertAll("Profile form does not show firstname " + firstname + " and surname " + surname,
          () -> assertThat(firstnameInput).hasValue(firstname),
          () -> assertThat(surnameInput).hasValue(surname)
      );
      return this;
    }
    ```

18. **Скриншотная проверка — исключение из правила 9** *(добавлено)*. Метод `checkScreenshot(name)` (для части страницы — `check<Часть>Screenshot(name)`, например `MyTravelsPage.checkFeedScreenshot`) снимает элемент `locator.screenshot` с `ScreenshotAnimations.DISABLED` и `ScreenshotCaret.HIDE` и сравнивает его через `new ScreenshotAssertions(BaselineStore.current()).assertMatches(name, png)` из пакета `visual`. Сравнение не ретраит, поэтому до снимка метод web-first assertions дожидается готовности: изображения `hasJSProperty("complete", true)`, контейнер без `aria-busy`. Имя эталона передаёт тест. Элемент без роли для снимка получает `data-test-id` на фронте. Тест со скриншотами лежит в пакете фичи и содержит `Visual` в имени класса (`MyTravelsVisualTest`).

## Локаторы

- `private final Locator` поля, инициализируются в конструкторе.
- Приоритет: `getByRole` с `setName(...).setExact(true)` → `getByLabel` → `getByText` → `id` / `name` → CSS по стабильному классу. XPath и селекторы по MUI-классам (`.css-xxxx`, `.Mui...`) не использовать.
- Исключение: локатор элемента, текст которого проверяется (`hasText`), не строится по этому тексту — иначе проверка ничего не проверяет. Для таких элементов — `id` / стабильный CSS-класс / роль без имени.
- Для `getByLabel` / `getByRole` с именем всегда `setExact(true)`: без него «Password» найдёт и кнопку с `aria-label="Show password"`.
- Перед написанием сверить локаторы с реальной разметкой: шаблоны Thymeleaf в `rfr-auth/src/main/resources/templates/`, компоненты фронта в `rfr-gql-client/src/` (тексты кнопок, `aria-label`, `id`). Если стенд запущен — можно посмотреть живую страницу через Playwright MCP.
- Регулярки в `hasURL(Pattern)` выполняются в браузере как JS RegExp: не использовать `Pattern.quote` (`\Q...\E` в JS не работает).
- **Элементы и `id` могут повторяться** *(добавлено)*: закрытые диалоги и порталы остаются в DOM. Такие элементы ищут внутри своей области (`main`, `dialog`, компонент). Ошибку strict mode violation исправляют сужением области, а не через `.first()` / `.nth()`.
- **Составное имя — фильтр по точному дочернему элементу** *(добавлено)*. Если имя элемента складывается из нескольких частей (иконка и текст, флаг и название), не искать по подстроке `hasText`: она находит и элементы, где искомое значение лишь часть текста («user1» найдёт и «user10», «Save» — и «Save draft»). Фильтровать по дочернему элементу с точным именем: `.filter(new Locator.FilterOptions().setHas(<локатор с setExact(true)>))`.
- **Нет ни имени, ни `id`** *(добавлено)*: CSS по атрибуту внутри области (например, `img:not([alt])` внутри `main`) и комментарий, почему этот локатор однозначен.
- **Не выбирать элемент по позиции** *(добавлено)*: `nth()` / `first()` / `last()` — новые данные на странице молча меняют, какой элемент выбран. Сужать область или фильтровать по содержимому.
- **Не действовать через JS** *(добавлено)*: `evaluate("el => el.click()")` и т.п. обходят проверки actionability (элемент видим, не перекрыт, активен) — тест сделает то, чего не смог бы пользователь. Только обычные `click()` / `fill()`; если действие не проходит — разобраться, что мешает.

## Шаблон страницы

```java
package io.student.rangiffler.page;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.options.AriaRole;
import io.qameta.allure.Step;
import io.student.rangiffler.config.TestConfig;
import io.student.rangiffler.page.component.Header;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;

public final class ProfilePage {

  public static final String URL = TestConfig.frontUrl() + "/profile";

  private final Page page;
  private final Header header;
  private final Locator firstnameInput;
  private final Locator surnameInput;
  private final Locator usernameInput;
  private final Locator saveButton;

  public ProfilePage(Page page) {
    this.page = page;
    this.header = new Header(page);
    this.firstnameInput = page.getByLabel("First Name");
    this.surnameInput = page.getByLabel("Surname");
    this.usernameInput = page.locator("#username");
    this.saveButton = page.getByRole(AriaRole.BUTTON, new Page.GetByRoleOptions().setName("Save").setExact(true));
  }

  public Header header() {
    return header;
  }

  @Step("Open profile page")
  public static ProfilePage open(Page page) {
    page.navigate(URL);
    return new ProfilePage(page);
  }

  @Step("Fill profile form: firstname={firstname}, surname={surname}")
  public ProfilePage fillProfileForm(String firstname, String surname) {
    firstnameInput.fill(firstname);
    surnameInput.fill(surname);
    return this;
  }

  @Step("Save profile")
  public ProfilePage saveProfile() {
    saveButton.click();
    return this;
  }

  @Step("Check that profile username is {username}")
  public ProfilePage checkUsername(String username) {
    assertThat(usernameInput).hasValue(username);
    return this;
  }
}
```

## Шаблон компонента

```java
package io.student.rangiffler.page.component;

public final class Header {

  private final Page page;
  private final Locator profileButton;

  public Header(Page page) {
    this.page = page;
    Locator self = page.getByRole(AriaRole.BANNER);
    this.profileButton = self.getByLabel("Profile");
  }

  @Step("Open profile from header")
  public ProfilePage openProfile() {
    profileButton.click();
    return new ProfilePage(page);
  }

  @Step("Check that header of an authenticated user is shown")
  public Header checkUserIsLoggedIn() {
    assertThat(profileButton).isVisible();
    return this;
  }
}
```

## Использование в тесте

Тест — цепочка действий и проверок результата, без проверок загрузки страниц (правило 10):

```java
LandingPage.open(page)
    .clickRegister()
    .fillRegistrationForm(username, password, password)
    .submitRegistrationForm()
    .checkRegistrationSuccess();
```

Организация тестов *(добавлено)*:

- Пакет по области приложения (`test/auth`, `test/profile`), негативные сценарии — в отдельном классе `*NegativeTest`.
- Тестовые данные готовятся фикстурами (`@User`), а не через UI, если сам UI-путь не предмет теста. Базового класса теста нет: общие шаги — `private static` метод в классе.
- Случайные данные только там, где нужна уникальность (имя пользователя, пароль). Остальные значения — конкретные константы, чтобы падение воспроизводилось.

## Комментарии

Без javadoc и комментариев, пересказывающих код («Страница профиля», «Нажимает кнопку»). Комментарий только когда он объясняет неочевидное «почему» (например, почему на страницу можно попасть только через определённый переход).
