package io.student.rangiffler.report;

import io.qameta.allure.listener.ContainerLifecycleListener;
import io.qameta.allure.listener.TestLifecycleListener;
import io.qameta.allure.model.ExecutableItem;
import io.qameta.allure.model.Parameter;
import io.qameta.allure.model.TestResult;
import io.qameta.allure.model.TestResultContainer;

import java.util.EnumSet;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;

public final class SecretRedaction implements TestLifecycleListener, ContainerLifecycleListener {

  private static final Set<Parameter.Mode> SECRET_MODES = EnumSet.of(Parameter.Mode.HIDDEN, Parameter.Mode.MASKED);
  private static final String MASK = "******";

  @Override
  public void beforeTestWrite(TestResult result) {
    Set<String> secrets = secrets(result);
    result.setName(redact(result.getName(), secrets));
    redact(result, secrets);
  }

  @Override
  public void beforeContainerWrite(TestResultContainer container) {
    Stream.concat(container.getBefores().stream(), container.getAfters().stream())
        .forEach(fixture -> {
          Set<String> secrets = secrets(fixture);
          fixture.setName(redact(fixture.getName(), secrets));
          redact(fixture, secrets);
        });
  }

  private static Set<String> secrets(ExecutableItem item) {
    return Stream.concat(
            item.getParameters().stream()
                .filter(parameter -> SECRET_MODES.contains(parameter.getMode()))
                .map(Parameter::getValue)
                .filter(value -> value != null && !value.isEmpty()),
            item.getSteps().stream().flatMap(step -> secrets(step).stream()))
        .collect(Collectors.toSet());
  }

  private static void redact(ExecutableItem item, Set<String> secrets) {
    item.getParameters().forEach(parameter -> parameter.setValue(redact(parameter.getValue(), secrets)));
    Optional.ofNullable(item.getStatusDetails()).ifPresent(details -> details
        .setMessage(redact(details.getMessage(), secrets))
        .setTrace(redact(details.getTrace(), secrets)));
    item.getSteps().forEach(step -> {
      step.setName(redact(step.getName(), secrets));
      redact(step, secrets);
    });
  }

  private static String redact(String text, Set<String> secrets) {
    if (text == null) {
      return null;
    }
    return secrets.stream().reduce(text, (redacted, secret) -> redacted.replace(secret, MASK));
  }
}
