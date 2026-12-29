package io.github.apuntesdejava.quarkusafondo;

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
                .body(is("Hello from Quarkus REST"));
    }

    @Test
    void testApplicationInfo() {
        given()
                .when().get("/hello/info")
                .then()
                .statusCode(200)
                .body(is("""
                Nombre: Issue Tracker
                Descripción: Aplicación de seguimiento de incidencias (pruebas)
                """));
    }
}
