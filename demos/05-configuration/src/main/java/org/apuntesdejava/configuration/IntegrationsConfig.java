package org.apuntesdejava.configuration;

import io.smallrye.config.ConfigMapping;
import io.smallrye.config.WithParentName;
import java.util.Map;
import java.util.Optional;

@ConfigMapping(prefix = "app.integrations")
public interface IntegrationsConfig {

    @WithParentName
    Map<String, Integration> integrations();

    interface Integration {
        String url();
        boolean enabled();
        Optional<Integer> timeout();

        Map<String, String> headers();
    }
}