package org.apuntesdejava.configuration;

import io.smallrye.config.ConfigMapping;
import io.smallrye.config.WithParentName;
import java.util.List;

@ConfigMapping(prefix = "app.servers")
public interface ServersConfig {

    @WithParentName
    List<Server> servers();

    interface Server {
        String name();
        String host();
    }
}