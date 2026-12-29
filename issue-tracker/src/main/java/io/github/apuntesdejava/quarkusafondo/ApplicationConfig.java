package io.github.apuntesdejava.quarkusafondo;

import io.smallrye.config.ConfigMapping;

@ConfigMapping(prefix = "app")
public interface ApplicationConfig {

    String name();

    String description();
}