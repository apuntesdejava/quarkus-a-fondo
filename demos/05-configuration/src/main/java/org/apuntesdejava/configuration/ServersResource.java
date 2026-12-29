package org.apuntesdejava.configuration;

import io.smallrye.config.SmallRyeConfig;
import jakarta.inject.Inject;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import org.eclipse.microprofile.config.ConfigProvider;

@Path("/servers")
@Produces(MediaType.TEXT_PLAIN)
public class ServersResource {

    @Inject
    ServersConfig serversConfig;

    @GET
    public String servers() {
        StringBuilder result = new StringBuilder();

        result.append("Total de servidores: ")
                .append(serversConfig.servers().size())
                .append("\n");

        for (int i = 0; i < serversConfig.servers().size(); i++) {
            ServersConfig.Server server = serversConfig.servers().get(i);

            result.append("[%d] %s -> %s%n"
                    .formatted(i, server.name(), server.host()));
        }

        return result.toString();
    }

    @GET
    @Path("/indices")
    public String serverIndices() {
        SmallRyeConfig config = ConfigProvider.getConfig()
                .unwrap(SmallRyeConfig.class);

        StringBuilder result = new StringBuilder();

        for (String name : config.getPropertyNames()) {
            if (name.startsWith("app.servers[")) {
                result.append(name).append("\n");
            }
        }

        return result.toString();
    }
}
