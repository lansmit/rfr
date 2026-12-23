package io.student.rangiffler.fixture;

import io.qameta.allure.Allure;
import io.qameta.allure.AllureExternalKey;
import io.qameta.allure.AllureLifecycle;
import io.qameta.allure.model.FixtureResult;
import io.qameta.allure.model.Status;
import io.qameta.allure.util.ResultsUtils;
import io.student.rangiffler.model.TestUser;

import java.util.function.BiConsumer;
import java.util.function.Supplier;

public final class AllureUserFixture implements UserFixture {

  private final UserFixture origin;
  private final String username;
  private final AllureExternalKey scope;
  private final AllureLifecycle lifecycle = Allure.getLifecycle();

  public AllureUserFixture(UserFixture origin, String username, AllureExternalKey scope) {
    this.origin = origin;
    this.username = username;
    this.scope = scope;
  }

  @Override
  public TestUser create() {
    return run((key, result) -> lifecycle.startBeforeFixture(scope, key, result),
        "Create user " + username, origin::create);
  }

  @Override
  public void close() {
    run((key, result) -> lifecycle.startAfterFixture(scope, key, result),
        "Delete user " + username, () -> {
          origin.close();
          return null;
        });
  }

  private <T> T run(BiConsumer<AllureExternalKey, FixtureResult> start, String name, Supplier<T> action) {
    AllureExternalKey key = AllureExternalKey.random(AllureUserFixture.class);
    start.accept(key, new FixtureResult().setName(name));
    try {
      T result = action.get();
      lifecycle.updateFixture(key, fixture -> fixture.setStatus(Status.PASSED));
      return result;
    } catch (RuntimeException failure) {
      lifecycle.updateFixture(key, fixture -> {
        ResultsUtils.getStatus(failure).ifPresent(fixture::setStatus);
        ResultsUtils.getStatusDetails(failure).ifPresent(fixture::setStatusDetails);
      });
      throw failure;
    } finally {
      lifecycle.stopFixture(key);
    }
  }
}
