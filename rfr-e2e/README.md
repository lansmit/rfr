# rfr-e2e

UI-тесты Rangiffler: JUnit 6 + Playwright Java + Allure 3.

## Перед запуском

Тесты ходят в настоящий стенд: логинятся через UI и создают пользователей напрямую в БД. Поэтому до запуска должны работать все сервисы. Проще всего поднять их одной командой из корня *(занятие 2)*:

```bash
./gradlew runAll    # MySQL, rfr-auth, rfr-api, фронт — в фоне, по порядку; остановить: ./gradlew stopAll
```

Или по отдельности (порядок важен):

```bash
bash localenv.sh                          # MySQL в Docker, :3306 (root/secret)
./gradlew :rfr-auth:bootRun               # :9001, стартует первым — rfr-api берёт у него ключи
./gradlew :rfr-api:bootRun                # :8081
cd rfr-gql-client && npm i && npm run dev # :3001
```

При первом запуске Playwright сам скачивает Chromium, поэтому первый прогон заметно дольше.

## Запуск

Все команды — из корня репозитория.

```bash
./gradlew e2e                                                              # UI-тесты (@UiTest → @Tag("ui")) на поднятом стенде
./gradlew :rfr-e2e:test                                                    # всё остальное: пробы extension'ов, демо; нужна только MySQL
./gradlew e2e --tests '*TabTest'                                           # часть UI-тестов
./gradlew :rfr-e2e:test --tests 'io.student.rangiffler.test.profile.ProfileTest'   # один класс
./gradlew :rfr-e2e:test --tests '*ProfileTest.avatarShouldBeSaved'         # один тест
./gradlew e2e -Drfr.headless=false                                         # с видимым браузером
./gradlew :rfr-e2e:test --tests '*MainPageTest' -Drfr.trace=on              # сохранить Playwright trace и у зелёного теста
./gradlew :rfr-e2e:showTrace -Ptrace=<путь к trace.zip>                    # открыть trace в Trace Viewer
```

Trace (скриншоты, DOM-снимки, исходники) пишется для каждого UI-теста, а сохраняется только у упавших: в `rfr-e2e/build/playwright/<класс>.<метод>-<браузер>/trace.zip` и вложением `trace.zip` в отчёт Allure (`TraceExtension`). С `-Drfr.trace=on` сохраняется и у зелёных. Zip можно открыть и на trace.playwright.dev: файл читается в браузере и никуда не загружается.

## Отчёт Allure

```bash
./gradlew :rfr-e2e:allureServe    # собрать отчёт и открыть в браузере
./gradlew :rfr-e2e:allureReport   # только собрать
```

В отчёте каждый метод Page Object — отдельный шаг с параметрами. Для упавшего теста прикладывается скриншот страницы.

Отчёт собирает Allure 3 по настройкам `rfr-e2e/allurerc.mjs`. Категории там раскладывают падения: `visual` — расхождение скриншота с эталоном, `stand` — недоступный стенд (сеть, база); остальные идут без категории.

Вместе с отчётом плагин `rfr-e2e/failures-plugin.mjs` пишет `build/reports/allure-report/allureReport/failures.md` — короткую сводку только упавших тестов: по категориям, внутри — по причине, со ссылками на `result.json`, фикстуры и повторы. Это первое, что стоит открыть при разборе падений, в том числе агенту: файл заменяет чтение десятков JSON из `build/allure-results`. Сводка описывает последний прогон и пишется заново при каждой сборке отчёта.

### Известные проблемы (resolutions)

Если тест падает на известном баге продукта, падение помечается ссылкой на issue: правило в `resolutions.rules` файла `rfr-e2e/allurerc.mjs`, шаблон ссылки — константа `issueLinks` там же. Тест остаётся красным, но в отчёте он во вкладке resolutions, а в `failures.md` — в разделе `Known issues`, и в шапке не считается новым падением.

Правило срабатывает, только если совпали оба условия: `testCaseId` (уникальный ID JUnit: класс, метод и типы параметров) и `messageRegexp` (начало сообщения проверки, на которой тест падает из-за бага). Если тот же тест упадёт по другой причине, сообщение будет другим, и падение покажется новым.

Сейчас правило одно: `PhotoDeleteTest` падает на моке `deletePhoto` в `rfr-api`, issue [#10](https://github.com/lansmit/rfr/issues/10).

- Переименовали тест, класс или поменяли параметры метода — обновите `testCaseId`, иначе правило молча перестанет срабатывать и падение станет новым.
- Баг починили и тест позеленел — удалите правило и закройте issue. Зелёный тест правило не трогает, поэтому забытое правило ничего не спрячет, но будет вводить в заблуждение.

Пока настроены resolutions, Allure при каждой сборке отчёта пишет `build/known-issues.json` — то же, что во вкладке resolutions, в виде JSON для скриптов. Его никто не читает, в git он не попадает.

## Настройки

По умолчанию тесты настроены на локальный стенд. Любое значение можно переопределить системным свойством `-Drfr.<ключ>=...` или переменной окружения `RFR_<КЛЮЧ>` (свойство важнее).

| Свойство | Переменная окружения | По умолчанию |
|---|---|---|
| `rfr.front.url` | `RFR_FRONT_URL` | `http://localhost:3001` |
| `rfr.auth.url` | `RFR_AUTH_URL` | `http://localhost:9001` |
| `rfr.api.url` | `RFR_API_URL` | `http://localhost:8081` |
| `rfr.headless` | `RFR_HEADLESS` | `true` |
| `rfr.browser` | `RFR_BROWSER` | `chromium` (`firefox`, `webkit`) |
| `rfr.commit` | `RFR_COMMIT` | короткий хеш `HEAD`, его передаёт Gradle; без Gradle — `unknown` |
| `rfr.auth.jdbc.url` | `RFR_AUTH_JDBC_URL` | `jdbc:mysql://localhost:3306/rangiffler-auth?serverTimezone=UTC` |
| `rfr.api.jdbc.url` | `RFR_API_JDBC_URL` | `jdbc:mysql://localhost:3306/rangiffler-api?serverTimezone=UTC` |
| `rfr.db.username` | `RFR_DB_USERNAME` | `root` |
| `rfr.db.password` | `RFR_DB_PASSWORD` | `secret` |
| `rfr.standCheck` | `RFR_STANDCHECK` | `true`: перед первым классом с тегом `ui` ждать MySQL, rfr-auth, rfr-api и фронт |
| `rfr.standTimeout` | `RFR_STANDTIMEOUT` | `180` — сколько секунд ждать стенд |
| `rfr.migrationCheck` | `RFR_MIGRATIONCHECK` | `false` (задача `e2e` ставит `true`): сверять миграции БД с бэкендами перед прогоном |
| `rfr.authMigrations` | `RFR_AUTHMIGRATIONS` | `../rfr-auth/src/main/resources/db/migration/rangiffler-auth` |
| `rfr.apiMigrations` | `RFR_APIMIGRATIONS` | `../rfr-api/src/main/resources/db/migration/rangiffler-api` |
| `rfr.screenshotDir` | `RFR_SCREENSHOTDIR` | `src/test/resources/screenshots` — базовые скриншоты, путь от каталога `rfr-e2e` |
| `rfr.updateScreenshots` | `RFR_UPDATESCREENSHOTS` | `false`; `true` — режим обновления эталонов: нет эталона или он не совпал — записать текущий скриншот и пропустить тест (`BaselineWrittenException`), совпал — тест проходит без записи; новые PNG проверяют глазами в pull request |

## Структура

```
src/test/
├── java/io/student/rangiffler/
│   ├── config/TestConfig          # адреса стенда, БД, headless
│   ├── jupiter/
│   │   ├── annotation/            # @UiTest, @User, @Theme (тема приложения на классе или методе)
│   │   └── extension/             # BrowserOptions (настройки @UsePlaywright), UserExtension; SuiteExtension — один раз на прогон,
│   │                              #   AllureEnvironmentExtension — environment.properties для Allure,
│   │                              #   StandReadinessExtension — ждёт стенд, StandSchemaExtension — сверка миграций
│   │                              #   (все три через META-INF/services, в этом порядке);
│   │                              #   ScreenshotDiffExtension (в @UiTest) — после теста находит все ScreenshotMismatchError,
│   │                              #   в том числе в assertAll, suppressed и причинах, и прикладывает их к Allure как image diff;
│   │                              #   ThemeExtension (в @UiTest) — тема из @Theme: метод → класс и его суперклассы → внешние классы @Nested,
│   │                              #   по умолчанию LIGHT; пишет mui-mode в localStorage до первого рендера и эмулирует
│   │                              #   prefers-color-scheme для Page и всех @Session; отдаёт тему параметром ColorTheme
│   ├── stand/StandService         # сервисы стенда и признаки их готовности
│   ├── fixture/UserFixture        # создание и удаление тестового пользователя
│   ├── data/                      # JDBC-репозитории rangiffler-auth / rangiffler-api
│   ├── model/                     # TestUser
│   ├── utils/                     # случайные данные, файлы из classpath
│   ├── network/                   # GraphQL на уровне сети: ожидания ответов (AppResponses, AwaitedGqlOperation) и стабы GqlStubs —
│   │                              #   hold (задержать), respond (ответ из файла), patch (одно поле настоящего ответа по JSON Path,
│   │                              #   Jayway json-path), error (ошибка бэкенда); пакет знает только config
│   ├── visual/                    # скриншотные тесты: BaselineStore — эталоны в <rfr.screenshotDir>/<ОС>/<браузер>/<имя>.png;
│   │                              #   ScreenshotAssertions — сравнение через image-comparison с допуском в % пикселей:
│   │                              #   без эталона MissingBaselineException (тест прерван), при различии ScreenshotMismatchError
│   │                              #   с ScreenshotDiff (эталон, текущий скриншот, разница); без JUnit Jupiter API и локаторов;
│   │                              #   при rfr.updateScreenshots=true записывает эталон и прерывает тест (BaselineWrittenException)
│   ├── page/                      # Page Object: Landing, Login, Register, MyTravels, Profile
│   │   └── component/             # общие куски UI: Header
│   └── test/
│       ├── auth/                  # регистрация, логин, негативный логин
│       ├── profile/               # профиль
│       └── fake/                  # проверка, что сборка и Allure работают
└── resources/
    ├── sql/                       # запросы для создания и удаления пользователей
    ├── img/                       # тестовые картинки (аватары)
    ├── screenshots/<ОС>/<браузер>/  # эталоны скриншотных тестов (*VisualTest), записываются с -Drfr.updateScreenshots=true;
    │                                #   у тестов в двух темах имя оканчивается на -light / -dark
    └── gql/                       # тела ответов GraphQL для GqlStubs.respond
```

### Как устроен тест

```java
@UiTest
class ProfileTest {

  @Test
  void locationShouldBeChanged(Page page, @User TestUser user) {
    login(page, user)
        .selectLocation("Canada")
        .saveProfile()
        .checkProfileSaved()
        .reload()
        .checkLocation("Canada");
  }
}
```

- `@UiTest` на классе: `@Tag("ui")` и `@UsePlaywright(BrowserOptions.class)`, `BrowserTimeoutsExtension`, `TraceExtension` и `@Timeout(30)`. Таймауты Playwright: действия 5 с (`rfr.actionTimeout`), навигация 30 с (`rfr.navigationTimeout`); тест целиком — не дольше 30 с. Браузер запускается один раз на поток, перед каждым тестом создаётся новый контекст и `Page` (локаль `en-US`, окно 1920×1080, `data-test-id` для `getByTestId`) и передаётся в тест.
- `@Theme(ColorTheme.DARK)` на классе или методе: тема приложения для `Page` и всех `@Session` теста. Задаётся через `localStorage['mui-mode']` до загрузки страницы, а не через `prefers-color-scheme`: MUI смотрит на системную тему только в режиме `system`, а по умолчанию у приложения `light`. Без аннотации — светлая тема. `@Theme` и `@Session` работают только в классе с `@UiTest` (в том числе во вложенном `@Nested`), иначе `ExtensionConfigurationException`: так у `Page` и всех сессий теста всегда одна тема. Чтобы прогнать одни тесты в двух темах, их кладут в абстрактный класс, а наследуют его `@Nested @Theme(LIGHT)` и `@Nested @Theme(DARK)`; тема приходит в тест параметром `ColorTheme` и входит в имя эталона (`MyTravelsThemeVisualTest`, `PeopleThemeVisualTest`).
- `@User` на параметре: перед тестом в `rangiffler-auth` создаётся пользователь со случайными именем и паролем (`@User(password = "...")` задаёт пароль явно). После теста он удаляется из обеих БД вместе со всеми своими данными. Профиль в `rangiffler-api` появляется при первом входе.
- Тест — цепочка действий и проверок через Page Object. Правила написания Page Object: [`.claude/skills/rfr-page-objects/SKILL.md`](../.claude/skills/rfr-page-objects/SKILL.md).

## Покрытие

| Класс | Сценарии |
|---|---|
| `auth/RegistrationTest` | регистрация нового пользователя и вход под ним |
| `auth/LoginTest` | вход пользователя со случайным и с заданным паролем |
| `auth/LoginNegativeTest` | неверный пароль; несуществующий пользователь |
| `profile/ProfileTest` | пустой профиль нового пользователя; сохранение имени, фамилии, аватара, страны по отдельности; чтение всех полей после перезагрузки; Reset возвращает сохранённые значения; Reset отменяет несохранённые изменения; ошибки при слишком длинных имени и фамилии |
