# Sesión 05 — Configuración en Quarkus

## Objetivo de aprendizaje

Al terminar esta sesión, el estudiante podrá definir propiedades de configuración para una aplicación Quarkus, utilizarlas desde Java, agruparlas en interfaces tipadas y comprender cómo se seleccionan los valores cuando intervienen distintas fuentes o perfiles. También podrá reconocer errores frecuentes de configuración e identificar qué valores pueden modificarse durante la ejecución y cuáles dependen de la construcción de la aplicación.

La sesión utiliza Quarkus 4.0.1, JDK 25 y Maven. Los ejemplos se desarrollan primero en `demos/05-configuration/` y después se aplican al proyecto transversal `issue-tracker/`.

## El problema que resuelve la configuración

Una aplicación necesita valores que cambian según dónde y cómo se ejecuta: direcciones de servicios, opciones de funcionamiento, límites y parámetros de integración. Incorporarlos directamente al código Java obliga a modificarlo cuando cambia el entorno. Quarkus permite declarar esas propiedades en fuentes de configuración y resolverlas mediante SmallRye Config, basado en MicroProfile Config.

Conviene distinguir tres preguntas: **dónde se define una propiedad**, **cuál de sus posibles valores prevalece** y **cuándo se puede cambiar**. Una propiedad puede figurar en varios archivos, estar definida para un perfil particular y recibir una sobrescritura desde una variable de entorno o una propiedad del sistema Java. El resultado depende de la resolución de configuración, no simplemente de qué archivo se editó más recientemente.

## Fuentes y precedencia

El archivo habitual de una aplicación es `src/main/resources/application.properties`. Quarkus también admite otras fuentes. Entre las fuentes predeterminadas más relevantes, la prioridad descendente es:

| Fuente                                                                     | Ordinal predeterminado | Prioridad   |
|----------------------------------------------------------------------------|-----------------------:|-------------|
| Propiedades del sistema Java (`-D`)                                        |                    400 | 1.ª (mayor) |
| Variables de entorno del proceso                                           |                    300 | 2.ª         |
| Archivo `.env` en el directorio de trabajo                                 |                    295 | 3.ª         |
| `config/application.properties` externo, relativo al directorio de trabajo |                    260 | 4.ª         |
| `application.properties` en el classpath                                   |                    250 | 5.ª         |
| `META-INF/microprofile-config.properties` en el classpath                  |                    100 | 6.ª (menor) |

Estos números representan los *ordinals* predeterminados; las fuentes adicionales y la configuración particular de ciertas fuentes pueden alterar el panorama. Cuando una misma propiedad está definida en varias fuentes, prevalece la fuente aplicable de mayor prioridad. Los perfiles introducen otra dimensión de selección que estudiaremos más adelante.

En la demo probamos tres valores distintos para `app.environment`. Con la variable de entorno `APP_ENVIRONMENT` activa, el valor del archivo fue reemplazado. Al iniciar el JAR con una propiedad del sistema Java, esta prevaleció sobre la variable de entorno:

```powershell
$env:APP_ENVIRONMENT = "valor desde variable de entorno"
java "-Dapp.environment=valor desde propiedad Java" -jar .\target\quarkus-app\quarkus-run.jar
```

El endpoint `/hello/environment` devolvió `Entorno configurado: valor desde propiedad Java`. Para eliminar la variable de la sesión actual de PowerShell después del experimento:

```powershell
Remove-Item Env:APP_ENVIRONMENT
```

No debe confundirse una variable de entorno del proceso con un archivo `.env`: son fuentes distintas y tienen prioridades diferentes.

## Propiedades individuales con `@ConfigProperty`

`@ConfigProperty` permite inyectar un valor por nombre:

```java
@ConfigProperty(name = "app.greeting.max-length")
int maxLength;
```

En el archivo de configuración:

```properties
app.greeting.max-length=   50
```

El valor se convierte a `int`. La demo comprobó que los espacios alrededor del número no impidieron obtener `50`. Un valor como `cincuenta`, en cambio, provoca un error de conversión durante la inicialización de la aplicación; no es una petición HTTP la que falla, sino la configuración requerida para arrancar.

También utilizamos un valor opcional:

```java
@ConfigProperty(
    name = "app.greeting.message",
    defaultValue = "Bienvenido desde el valor predeterminado"
)
Optional<String> message;
```

Una propiedad obligatoria ausente impide resolver la inyección. `Optional<String>` permite representar la ausencia de valor, mientras que `defaultValue` aporta un valor alternativo cuando la propiedad no se encuentra. Sin embargo, **ausente** y **explícitamente vacía** no son situaciones idénticas. En nuestros experimentos, `app.greeting.message=` produjo un `Optional.empty()` incluso con un valor predeterminado declarado. Es una diferencia importante cuando se pretende desactivar un valor mediante configuración.

El recurso utiliza `message.orElse("La propiedad fue eliminada")` para mostrar un resultado cuando el `Optional` no contiene valor. Esa cadena pertenece a la lógica de la aplicación, y no debe confundirse con el valor predeterminado definido en la anotación.

### Espacios y valores originales

El lector de propiedades y la conversión de tipos pueden tratar los espacios de manera distinta. En la investigación probamos valores de texto con espacios iniciales escapados y espacios finales, y contrastamos la respuesta HTTP con la longitud de la cadena. No conviene deducir la presencia o ausencia de espacios solamente por su apariencia en una terminal.

Para examinar el valor declarado y el valor resuelto utilizamos `ConfigValue`, como se muestra en la sección de diagnóstico.

## Configuración agrupada con `@ConfigMapping`

Cuando varias propiedades comparten una raíz, puede ser más claro definir una interfaz tipada:

```java
@ConfigMapping(prefix = "app.greeting")
public interface GreetingConfig {
    @WithDefault("Bienvenido desde ConfigMapping")
    Optional<String> message();

    @WithDefault("50")
    int maxLength();

    Format format();

    interface Format {
        String prefix();
        String suffix();
        boolean uppercase();
    }
}
```

Esta interfaz relaciona `maxLength()` con `app.greeting.max-length` y los métodos de `Format` con propiedades como `app.greeting.format.uppercase`. En la demo:

```properties
app.greeting.format.prefix=>>>
app.greeting.format.suffix=<<<
app.greeting.format.uppercase=true
```

`GreetingResource` recibe la interfaz mediante inyección y utiliza sus valores para construir `/hello/formatted`. Los grupos anidados permiten expresar estructura sin crear una clase independiente para cada propiedad.

Las propiedades obligatorias deben existir y poder convertirse a los tipos declarados. Al retirar `app.greeting.format.suffix` durante los experimentos, Quarkus rechazó la configuración al arrancar. Los valores predeterminados y `Optional` pueden utilizarse cuando la ausencia de una propiedad es válida, pero no deben añadirse indiscriminadamente para ocultar errores de configuración.

## Colecciones indexadas

La interfaz `ServersConfig` representa una lista de grupos:

```java
@ConfigMapping(prefix = "app.servers")
public interface ServersConfig {
    @WithParentName
    List<Server> servers();

    interface Server {
        String name();
        String host();
    }
}
```

`@WithParentName` evita exigir una ruta redundante como `app.servers.servers[0].name`. Los elementos se definen mediante índices:

```properties
app.servers[1].name=principal
app.servers[1].host=localhost
app.servers[3].name=respaldo
app.servers[3].host=IP-1
app.servers[10].name=externo
app.servers[10].host=example.com
```

SmallRye Config ordena los elementos por sus índices numéricos, pero no conserva los huecos en la lista Java. Por eso los índices originales `[1]`, `[3]` y `[10]` producen posiciones consecutivas en `List<Server>`.

El endpoint `/servers/indices` inspecciona los nombres originales mediante `getPropertyNames()`. Este método no garantiza un orden de enumeración; su resultado no debe confundirse con el orden de la lista mapeada.

## Mapas dinámicos y claves especiales

No siempre se conocen de antemano todas las claves de configuración. `IntegrationsConfig` muestra un mapa cuyos elementos representan integraciones:

```java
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
```

Las propiedades `app.integrations.github.*`, `app.integrations.gitlab.*` y `app.integrations.jenkins.*` forman entradas del mapa. `timeout()` es opcional; por ejemplo, Jenkins utiliza `30`, mientras que otras integraciones pueden no definirlo.

Los encabezados son otro mapa, anidado en cada integración. Cuando una clave debe contener un punto literal, se escribe entre comillas en el nombre de la propiedad:

```properties
app.integrations.github.headers.Accept=application/json
app.integrations.github.headers."X-Client.Version"=4.0.1
```

En el segundo caso, `X-Client.Version` es una sola clave, no dos niveles de configuración. Conviene utilizar consistentemente la misma forma de nombrar una clave en todas las fuentes.

No debe suponerse que `Map<String, Object>` resuelve automáticamente árboles arbitrarios de profundidad desconocida. En nuestra prueba con ese tipo, SmallRye Config no encontró un conversor para `Object`. Para datos con estructura definida, una interfaz tipada suele ser la elección adecuada; para inspección arbitraria puede utilizarse la API programática, pero construir un árbol de objetos requiere lógica adicional.

## YAML y combinación de fuentes

Quarkus incorpora soporte YAML mediante la extensión `quarkus-config-yaml`. En esta sesión se añadió con Maven:

```powershell
.\mvnw.cmd quarkus:add-extension "-Dextensions=quarkus-config-yaml"
```

La demo utiliza deliberadamente tanto `application.properties` como `application.yaml`, con definiciones que se superponen. Esta mezcla es un **experimento sobre precedencia**, no una recomendación de mantener siempre ambos formatos en una aplicación real. La documentación de Quarkus indica que, cuando ambos están presentes, los valores de `application.yaml` tienen prioridad sobre los de `application.properties`.

```yaml
app:
  greeting:
    message: "Hola desde YAML"
  servers:
    - name: "servidor-yaml-1"
      host: "localhost"
    - name: "servidor-yaml-2"
  integrations:
    github:
      url: "https://yaml.github.example"
      enabled: false
      headers:
        Accept: "application/xml"
        "X-Client.Version": "5.0"
```

En la demo, `/hello` devuelve `Hola desde YAML` aunque `application.properties` tenga `app.greeting.message=`. Los atributos de las integraciones se resuelven individualmente: los valores de GitHub presentes en YAML sobrescriben los homólogos de `.properties`, mientras otras propiedades permanecen disponibles.

Las listas merecen especial atención. YAML genera entradas con índices `[0]` y `[1]`; el archivo `.properties` contiene `[1]`, `[3]` y `[10]`. La resolución se realiza por propiedad, por lo que un elemento con el mismo índice puede recibir atributos de diferentes fuentes. En nuestro experimento, el servidor YAML de índice `[1]` aporta `name`, mientras `host` se resuelve desde `.properties`. El endpoint `/servers` muestra una lista de cuatro servidores. Esa combinación intencional exige una explicación para que no parezca un error accidental en la configuración.

## Perfiles de configuración

Los perfiles permiten definir valores según el contexto de ejecución. Quarkus activa automáticamente `dev` al utilizar Development Mode, `test` durante las pruebas con `@QuarkusTest` y `prod` al ejecutar normalmente una aplicación empaquetada.

En la demo utilizamos la sintaxis `%perfil`:

```properties
app.environment=general
%dev.app.environment=desarrollo
%prod.app.environment=produccion
%staging.app.environment=preproduccion
```

`/hello/environment` permitió comprobar `desarrollo` en Dev Mode, `produccion` en la ejecución normal del JAR y `preproduccion` al activar el perfil personalizado `staging`. Si se selecciona un perfil que no define esa propiedad, se utiliza el valor general `app.environment=general`.

Para activar un perfil personalizado en Maven, en PowerShell:

```powershell
.\mvnw.cmd quarkus:dev "-Dquarkus.profile=staging"
```

También probamos construir y ejecutar la demo con `staging`:

```powershell
.\mvnw.cmd package "-Dquarkus.profile=staging"
java -jar .\target\quarkus-app\quarkus-run.jar
```

La activación de un perfil no es equivalente a cambiar el modo de ejecución. Development Mode sigue siendo Development Mode aunque se seleccione un perfil personalizado. Además, algunas propiedades de Quarkus se fijan durante la construcción; no debe suponerse que cambiar el perfil al iniciar un JAR permite modificar todas las opciones de Quarkus sin reconstruirlo.

### Archivos separados por perfil

En el Issue Tracker utilizamos archivos distintos:

```text
src/main/resources/
├── application.properties
├── application-dev.properties
└── application-prod.properties
src/test/resources/
└── application.properties
```

`application.properties` define el nombre y la descripción general. `application-dev.properties` y `application-prod.properties` cambian únicamente la descripción. Un archivo de perfil puede sobrescribir una propiedad y dejar que las demás procedan del archivo principal.

Es importante distinguir `application-test.properties` —un archivo seleccionado por perfil— de `src/test/resources/application.properties` —un recurso exclusivo del classpath de pruebas—. Nuestra decisión para el Issue Tracker fue mantener la configuración de pruebas en `src/test/resources`, fuera de los recursos principales.

Lo verificamos de tres maneras: las pruebas con `@QuarkusTest` recibieron la descripción `(pruebas)`; `target/test-classes/application.properties` contenía esa definición; y la inspección directa del JAR mostró la configuración general, no la de pruebas. Los archivos `application-dev.properties` y `application-prod.properties`, en cambio, sí estaban incluidos en el JAR. `@QuarkusIntegrationTest` tiene un ciclo de ejecución diferente, que estudiaremos en el bloque dedicado a testing.

## Configuración externa al artefacto

Quarkus también puede cargar `config/application.properties` desde el directorio de trabajo desde el que se inicia el JAR. En el experimento del Issue Tracker creamos temporalmente:

```text
issue-tracker/
├── config/
│   └── application.properties
└── target/quarkus-app/
```

Con este contenido:

```properties
app.description=Descripción desde configuración externa
```

Al iniciar el JAR desde `issue-tracker`, `/hello/info` devolvió esa descripción, incluso por encima del valor definido en el `application-prod.properties` interno. No fue necesario modificar el código ni reconstruir el artefacto. El archivo temporal se eliminó una vez realizada la comprobación.

La ubicación relativa importa: iniciar el mismo JAR con otro directorio de trabajo puede hacer que Quarkus busque el archivo externo en un lugar diferente. En despliegues reales conviene definir explícitamente cómo se proporciona la configuración y documentar la ubicación de los archivos.

### Relación con los despliegues en contenedores

Un orquestador como Kubernetes puede exponer valores de un ConfigMap como variables de entorno, y Quarkus los resolverá mediante su fuente normal de variables de entorno. No es necesario introducir Kubernetes en el código de esta sesión. Este ejemplo ayuda a entender por qué la precedencia de fuentes resulta útil en un despliegue. Los ConfigMaps no deben utilizarse como almacén de secretos; además, actualizar un ConfigMap no modifica automáticamente las variables de entorno de un proceso ya iniciado.

Las credenciales y otros datos sensibles no deben colocarse directamente en ejemplos versionados con valores reales. La estrategia de secretos y despliegues se estudiará cuando corresponda.

## Inspección de valores y fuentes

La API programática permite averiguar no solo el valor efectivo, sino también su origen:

```java
SmallRyeConfig config = ConfigProvider.getConfig()
        .unwrap(SmallRyeConfig.class);

var value = config.getConfigValue("app.greeting.message");

String raw = value.getRawValue();
String resolved = value.getValue();
String source = value.getConfigSourceName();
```

En `/config/inspect`, tanto el valor original como el resuelto fueron `Hola desde YAML` y el origen fue un `YamlConfigSource`. `/config/yaml-source` muestra de forma más breve el valor efectivo y su fuente. `/config/metadata` quedó como herramienta para inspeccionar propiedades bajo `app.metadata.*`; actualmente no hay propiedades activas con ese prefijo y su respuesta es vacía.

`getPropertyNames()` permite enumerar nombres, pero el orden no está garantizado. En Quarkus 4.0.1 utilizamos `getConfigValue(name).getRawValue()` para obtener el valor original; no basamos la demo en un método `SmallRyeConfig.getRawValue(String)` que no estaba disponible en la versión experimentada.

Estas operaciones son útiles para aprender y diagnosticar. Una aplicación no debería exponer sin control todos los valores efectivos de configuración mediante endpoints HTTP: podrían contener información sensible.

## Demo aislada: `demos/05-configuration/`

La demo organiza los ejemplos en cuatro recursos REST y tres interfaces de configuración:

| Recurso                    | Rutas principales                                                                         | Concepto                                          |
|----------------------------|-------------------------------------------------------------------------------------------|---------------------------------------------------|
| `GreetingResource`         | `/hello`, `/hello/max-length`, `/hello/mapping`, `/hello/formatted`, `/hello/environment` | Valores individuales, mappings, grupos y perfiles |
| `ServersResource`          | `/servers`, `/servers/indices`                                                            | Listas e índices originales                       |
| `IntegrationsResource`     | `/integrations`, `/integrations/headers`                                                  | Mapas dinámicos y anidados                        |
| `ConfigInspectionResource` | `/config/inspect`, `/config/metadata`, `/config/yaml-source`                              | Inspección programática y fuentes                 |

Las interfaces correspondientes son `GreetingConfig`, `ServersConfig` e `IntegrationsConfig`. La extensión YAML es la única incorporación específica para estudiar este formato; la demo no necesita una base de datos, contenedores ni herramientas auxiliares.

Los comandos ejecutados durante la sesión se recopilarán en `commands.md`. Los endpoints REST se utilizan aquí como un vehículo observable para la configuración; el desarrollo de servicios REST se estudiará en su propio momento del curso.

## Incorporación al Issue Tracker

En el proyecto transversal añadimos dos propiedades:

```properties
app.name=Issue Tracker
app.description=Aplicación de seguimiento de incidencias
```

La interfaz `ApplicationConfig` las agrupa:

```java
@ConfigMapping(prefix = "app")
public interface ApplicationConfig {
    String name();
    String description();
}
```

`GreetingResource` la inyecta y publica temporalmente `/hello/info`, que permite comprobar el nombre y la descripción de la aplicación. Esta capacidad es deliberadamente pequeña: todavía no incorporamos entidades, persistencia ni seguridad. La configuración podrá reutilizarse cuando el Issue Tracker evolucione.

El proyecto también contiene una descripción diferenciada para `dev`, otra para `prod` y una exclusiva de pruebas. En nuestros experimentos verificamos las tres mediante respuestas HTTP y pruebas automatizadas.

## Pruebas y verificaciones

La demo superó `mvn clean verify` después de la reorganización de sus recursos. Posteriormente se añadió la prueba de `/hello/environment` bajo el perfil `test`, y `mvn test` terminó con dos pruebas superadas. El Issue Tracker también pasó de una prueba generada a dos pruebas superadas al incorporar la verificación de `/hello/info` con la descripción del classpath de pruebas.

Estos resultados corresponden a las ejecuciones realizadas durante la preparación de la sesión; no equivalen a una cobertura automática completa de todos los escenarios. En particular, los errores de arranque, la precedencia entre fuentes, los mapas y las listas se exploraron manualmente.

Al reproducir la sesión, conviene comprobar al menos que los valores efectivos cambian con el perfil, que un dato de prueba no sustituye al recurso distribuido, que los índices discontinuos generan una lista consecutiva y que el origen mostrado por `ConfigValue` corresponde a la fuente esperada.

## Errores y decisiones frecuentes

**Propiedad obligatoria ausente.** Si un campo o un miembro de un mapping requiere un valor y no existe una alternativa válida, Quarkus puede impedir el arranque. En nuestros experimentos apareció `SRCFG00014` al retirar miembros obligatorios.

**Conversión inválida.** Un valor no convertible al tipo declarado, como texto arbitrario para un `int`, causa un error de configuración (`SRCFG00039`/`SRCFG00029` en las pruebas realizadas).

**Valor vacío frente a valor inexistente.** No debe darse por hecho que `nombre=` equivale a no declarar la propiedad. En la demo obtuvimos `Optional.empty()` para una cadena explícitamente vacía.

**Propiedad desconocida en un mapping.** Los mappings pueden detectar propiedades no representadas en su estructura y producir un fallo de validación (`SRCFG00050` en nuestra investigación). Por eso convino restringir `ServersConfig` a `app.servers`, en lugar de mapear indiscriminadamente todo el prefijo `app`.

**Mapas arbitrarios.** `Map<String, Object>` no construyó el árbol libre que pretendíamos; faltaba un conversor para `Object` (`SRCFG00013`). Un `Map<String, Integration>` sí funciona porque su estructura está definida.

**Confundir índice original con posición Java.** Los huecos entre `[1]`, `[3]` y `[10]` desaparecen al construir la lista, aunque los nombres de propiedad originales siguen disponibles para inspección.

**Suponer que un perfil inexistente provoca un error.** Si no hay propiedades específicas para ese perfil, puede aplicarse el valor general. El arranque solo fallará si alguna propiedad necesaria termina sin un valor válido.

**Distribuir configuración de pruebas.** Un `%test.*` incluido en los recursos principales puede formar parte del artefacto. Cuando la configuración existe exclusivamente para `@QuarkusTest`, mantenerla en `src/test/resources` permite separarla del contenido principal.

**Exponer configuración sensible.** Los endpoints de inspección son didácticos. En sistemas reales deben evitarse respuestas que revelen credenciales, tokens o detalles internos.

## Resultado final

Al concluir, disponemos de una demo que muestra configuración individual y tipada, estructuras anidadas, colecciones, mapas, YAML, perfiles y origen de valores. El Issue Tracker incorpora su primera configuración de aplicación y distingue desarrollo, producción y pruebas sin añadir funcionalidades ajenas al tema. También se ha comprobado que una fuente externa puede sobrescribir valores del JAR y que las propiedades del sistema Java prevalecen sobre variables de entorno y archivos.

Esta sesión se apoya en Dev UI, presentada en la sesión anterior: ahora la pantalla Configuration tiene un significado concreto, porque sabemos de dónde proceden los valores y por qué uno prevalece sobre otro. Los siguientes temas del curso podrán reutilizar esta base sin volver a explicar todo el mecanismo de configuración.

## Fuentes oficiales

- Quarkus — Configuration reference: https://quarkus.io/guides/config-reference
- Quarkus — Mapping configuration to objects: https://quarkus.io/guides/config-mappings
- Quarkus — YAML configuration: https://quarkus.io/guides/config-yaml
- Kubernetes — ConfigMaps: https://kubernetes.io/docs/concepts/configuration/configmap/
