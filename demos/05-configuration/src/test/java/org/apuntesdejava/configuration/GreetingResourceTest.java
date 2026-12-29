package org.apuntesdejava.configuration;

import static org.hamcrest.CoreMatchers.is;
import org.junit.jupiter.api.Test;

import io.quarkus.test.junit.QuarkusTest;
import static io.restassured.RestAssured.given;

@QuarkusTest
class GreetingResourceTest {

    @Test
    void testHelloEndpoint() {
        given()
                .when().get("/hello")
                .then()
                .statusCode(200)
                .body(is("Hola desde YAML"));
    }

    @Test
    void testEnvironment() {
        given()
                .when().get("/hello/environment")
                .then()
                .statusCode(200)
                .body(is("Entorno configurado: pruebas"));
    }
}
