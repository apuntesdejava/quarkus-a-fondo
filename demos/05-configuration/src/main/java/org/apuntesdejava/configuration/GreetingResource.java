package org.apuntesdejava.configuration;

import java.util.Optional;

import org.eclipse.microprofile.config.ConfigProvider;
import org.eclipse.microprofile.config.inject.ConfigProperty;

import io.smallrye.config.SmallRyeConfig;
import jakarta.inject.Inject;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;

@Path("/hello")
public class GreetingResource {

    @ConfigProperty(name = "app.greeting.message", defaultValue = "Bienvenido desde el valor predeterminado")
    Optional<String> message;

    @ConfigProperty(name = "app.greeting.max-length")
    int maxLength;

    @Inject
    GreetingConfig greetingConfig;

    @Inject
    ServersConfig serversConfig;

    @Inject
    IntegrationsConfig integrationsConfig;

    @GET
    @Produces(MediaType.TEXT_PLAIN)
    public String hello() {
        return message.orElse("La propiedad fue eliminada");
    }

    @GET
    @Path("/inspect")
    @Produces(MediaType.TEXT_PLAIN)
    public String inspect() {
        SmallRyeConfig config = ConfigProvider.getConfig()
                .unwrap(SmallRyeConfig.class);

        var value = config.getConfigValue("app.greeting.message");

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
    @Path("/max-length")
    @Produces(MediaType.TEXT_PLAIN)
    public String maxLength() {
        return "Valor: %d | Tipo Java: %s"
                .formatted(maxLength, ((Object) maxLength).getClass().getSimpleName());
    }

    @GET
    @Path("/mapping")
    @Produces(MediaType.TEXT_PLAIN)
    public String mapping() {
        return """
                Mensaje: %s
                Longitud máxima: %d
                """.formatted(
                greetingConfig.message().orElse("Mensaje no configurado"),
                greetingConfig.maxLength());
    }

    @GET
    @Path("/formatted")
    @Produces(MediaType.TEXT_PLAIN)
    public String formatted() {
        GreetingConfig.Format format = greetingConfig.format();

        String message = greetingConfig.message()
                .orElse("Mensaje no configurado");

        if (format.uppercase()) {
            message = message.toUpperCase();
        }

        return format.prefix() + " " + message + " " + format.suffix();
    }

    @GET
    @Path("/servers")
    @Produces(MediaType.TEXT_PLAIN)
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
    @Path("/servers/indices")
    @Produces(MediaType.TEXT_PLAIN)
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

    @GET
    @Path("/integrations")
    @Produces(MediaType.TEXT_PLAIN)
    public String integrations() {
        StringBuilder result = new StringBuilder();

        integrationsConfig.integrations().forEach((name, integration) -> {
            String timeout = integration.timeout()
                    .map(String::valueOf)
                    .orElse("No configurado");

            result.append("%s -> %s (enabled: %s, timeout: %s)%n"
                    .formatted(
                            name,
                            integration.url(),
                            integration.enabled(),
                            timeout));
        });

        return result.toString();
    }
}