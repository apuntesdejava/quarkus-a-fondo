package org.apuntesdejava.configuration;

import java.util.Optional;

import org.eclipse.microprofile.config.inject.ConfigProperty;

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

    @ConfigProperty(name = "app.environment")
    String environment;

    @GET
    @Produces(MediaType.TEXT_PLAIN)
    public String hello() {
        return message.orElse("La propiedad fue eliminada");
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
    @Path("/environment")
    @Produces(MediaType.TEXT_PLAIN)
    public String environment() {
        return "Entorno configurado: " + environment;
    }

}
