---
marp: true
theme: default
paginate: true
size: 16:9
style: |
  section { font-family: 'Arial', sans-serif; padding: 55px 70px; }
  h1 { color: #164e63; }
  h2 { color: #164e63; }
  code { font-size: 0.87em; }
  pre { border-radius: 10px; }
  strong { color: #0e7490; }
  section.lead { display: flex; flex-direction: column; justify-content: center; }
  section.lead h1 { font-size: 2.5em; }
  section.lead p { font-size: 1.15em; }
---

<!-- _class: lead -->

# Configuración en Quarkus

**Sesión 05 · Quarkus a Fondo**

De una propiedad a una aplicación configurable

---

# ¿Por qué configurar?

**Un mismo código, distintos valores según dónde se ejecuta.**

```text
                Aplicación Quarkus
                       │
          ┌────────────┼────────────┐
          ▼            ▼            ▼
       desarrollo    pruebas     producción
```

Nombre, mensajes, direcciones y parámetros operativos.

---

# Fuentes y precedencia

Si varias fuentes definen la misma propiedad, **gana la de mayor prioridad**.

| Fuente | Ordinal predeterminado |
|---|---:|
| Propiedad Java (`-D`) | **400** |
| Variable de entorno | **300** |
| `config/application.properties` externo | **260** |
| Configuración del classpath | **250** |

**Mayor ordinal = mayor prioridad.** Los perfiles son otra dimensión de la resolución.

---

# Una propiedad, un campo Java

`application.properties`

```properties
app.greeting.max-length=50
```

`GreetingResource.java`

```java
@ConfigProperty(name = "app.greeting.max-length")
int maxLength;
```

Quarkus **convierte** el texto al tipo solicitado.

---

# Obligatoria, opcional o predeterminada

```java
@ConfigProperty(name = "app.greeting.message")
String required;
```

```java
@ConfigProperty(name = "app.greeting.message")
Optional<String> optional;
```

```java
@ConfigProperty(
    name = "app.greeting.message",
    defaultValue = "Bienvenido")
String withDefault;
```

**Ausente** y **explícitamente vacía** no siempre se comportan igual.

---

# Configuración agrupada con `@ConfigMapping`

```java
@ConfigMapping(prefix = "app.greeting")
interface GreetingConfig {
    Optional<String> message();
    int maxLength();
    Format format();

    interface Format {
        String prefix();
        String suffix();
        boolean uppercase();
    }
}
```

Una interfaz tipada representa una estructura de propiedades.

---

# Listas de objetos

```properties
app.servers[1].name=principal
app.servers[1].host=localhost
app.servers[3].name=respaldo
app.servers[3].host=IP-1
```

```java
@WithParentName
List<Server> servers();
```

**Los índices de configuración no son necesariamente los índices finales de la lista Java.**

---

# Mapas con claves dinámicas

```properties
app.integrations.github.url=https://api.github.com
app.integrations.github.enabled=true
app.integrations.jenkins.timeout=30
```

```java
@WithParentName
Map<String, Integration> integrations();
```

Las claves (`github`, `jenkins`…) se descubren desde la configuración.

---

# YAML: otra manera de expresar la estructura

```yaml
app:
  greeting:
    message: "Hola desde YAML"
  integrations:
    github:
      enabled: false
```

Extensión: `quarkus-config-yaml`.

**En la demo conviven YAML y `.properties` intencionalmente** para observar cómo se combinan las fuentes.

---

# Perfiles: valores según el contexto

En `application.properties`:

```properties
app.environment=general
%dev.app.environment=desarrollo
%prod.app.environment=produccion
```

En el Issue Tracker:

```text
src/main/resources/application.properties
src/main/resources/application-dev.properties
src/main/resources/application-prod.properties
src/test/resources/application.properties
```

**La configuración exclusiva de pruebas se mantiene fuera del artefacto principal.**

---

# Configuración sin reconstruir

En PowerShell:

```powershell
$env:APP_ENVIRONMENT = "valor desde variable de entorno"
```

En Quarkus:

```java
@ConfigProperty(name = "app.environment")
String environment;
```

**Una variable de entorno puede sobrescribir el valor empaquetado.**

---

# Del experimento al Issue Tracker

`application.properties`

```properties
app.name=Issue Tracker
app.description=Aplicación de seguimiento de incidencias
```

`ApplicationConfig.java`

```java
@ConfigMapping(prefix = "app")
interface ApplicationConfig {
    String name();
    String description();
}
```

**Una configuración pequeña, tipada y reutilizable.**

---
