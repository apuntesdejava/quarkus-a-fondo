package org.apuntesdejava.configuration;

import jakarta.inject.Inject;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;

@Path("/integrations")
@Produces(MediaType.TEXT_PLAIN)
public class IntegrationsResource {

    @Inject
    IntegrationsConfig integrationsConfig;

    @GET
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

    @GET
    @Path("/headers")
    public String integrationHeaders() {
        StringBuilder result = new StringBuilder();

        integrationsConfig.integrations().forEach((name, integration) -> {
            result.append("Integración: %s%n".formatted(name));

            integration.headers().forEach((header, value) -> {
                result.append("  [%s] = %s%n".formatted(header, value));
            });
        });

        return result.toString();
    }
}