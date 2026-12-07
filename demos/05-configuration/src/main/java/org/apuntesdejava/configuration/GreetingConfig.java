package org.apuntesdejava.configuration;

import java.util.Optional;

import io.smallrye.config.ConfigMapping;
import io.smallrye.config.WithDefault;

@ConfigMapping(prefix = "app.greeting")
public interface GreetingConfig {

    @WithDefault("Bienvenido desde ConfigMapping")
    Optional<String> message();

    @WithDefault("50")
    int maxLength();

    Format format();

    interface Format {
        String prefix();

        String suffix();

        boolean uppercase();
    }

}