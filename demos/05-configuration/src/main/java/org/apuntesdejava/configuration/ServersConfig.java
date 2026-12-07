package org.apuntesdejava.configuration;

import io.smallrye.config.ConfigMapping;
import java.util.List;

@ConfigMapping(prefix = "app")
public interface ServersConfig {

    List<Server> servers();

    interface Server {
        String name();
        String host();
    }
}