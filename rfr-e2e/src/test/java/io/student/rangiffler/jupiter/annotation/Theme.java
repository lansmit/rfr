package io.student.rangiffler.jupiter.annotation;

import io.student.rangiffler.domain.ColorTheme;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

@Target({ElementType.TYPE, ElementType.METHOD})
@Retention(RetentionPolicy.RUNTIME)
public @interface Theme {

  ColorTheme value();
}
