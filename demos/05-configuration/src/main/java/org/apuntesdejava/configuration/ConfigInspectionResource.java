package org.apuntesdejava.configuration;

import io.smallrye.config.SmallRyeConfig;
import org.eclipse.microprofile.config.ConfigProvider;

import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;

@Path("/config")
@Produces(MediaType.TEXT_PLAIN)
public class ConfigInspectionResource {

    private SmallRyeConfig config() {
        return ConfigProvider.getConfig()
                .unwrap(SmallRyeConfig.class);
    }

    @GET
    @Path("/inspect")
    public String inspect() {
        var value = config()
                .getConfigValue("app.greeting.message");

        return """
                Raw value: [%s]
                Resolved value: [%s]
                Config source: %s
                """.formatted(
                value.getRawValue(),
                value.getValue(),
                value.getConfigSourceName());
    }

    @GET
    @Path("/metadata")
    public String metadata() {
        StringBuilder result = new StringBuilder();

        for (String name : config().getPropertyNames()) {
            if (name.startsWith("app.metadata.")) {
                String value = config()
                        .getConfigValue(name)
                        .getRawValue();

                result.append("%s = %s%n"
                        .formatted(name, value));
            }
        }

        return result.toString();
    }

    @GET
    @Path("/yaml-source")
    public String yamlSource() {
        var value = config()
                .getConfigValue("app.greeting.message");

        return """
                Valor: %s
                Fuente: %s
                """.formatted(
                value.getValue(),
                value.getConfigSourceName());
    }
}
