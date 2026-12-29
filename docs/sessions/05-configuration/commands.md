# Sesión 05 — Configuración: comandos

Los comandos están escritos para **PowerShell** en Windows. Se ejecutan desde la raíz del repositorio, salvo indicación contraria. Utilizamos Maven Wrapper; no se requiere Quarkus CLI.

## Demo aislada

```powershell
cd .\demos\05-configuration
.\mvnw.cmd quarkus:dev
```

En **otra terminal PowerShell**:

```powershell
Invoke-RestMethod http://localhost:8080/hello
Invoke-RestMethod http://localhost:8080/hello/max-length
Invoke-RestMethod http://localhost:8080/hello/mapping
Invoke-RestMethod http://localhost:8080/hello/formatted
```

Para observar las colecciones y los mapas dinámicos:

```powershell
Invoke-RestMethod http://localhost:8080/servers
Invoke-RestMethod http://localhost:8080/integrations
Invoke-RestMethod http://localhost:8080/integrations/headers
```

Para inspeccionar el origen efectivo del valor configurado en YAML:

```powershell
Invoke-RestMethod http://localhost:8080/config/inspect
```

## Perfiles predeterminados

Con Dev Mode activo:

```powershell
Invoke-RestMethod http://localhost:8080/hello/environment
```

En la terminal donde se ejecuta Quarkus, detener Dev Mode con `Ctrl+C`. En esa misma terminal:

```powershell
.\mvnw.cmd test
.\mvnw.cmd package
java -jar .\target\quarkus-app\quarkus-run.jar
```

Desde otra terminal, mientras se ejecuta el JAR:

```powershell
Invoke-RestMethod http://localhost:8080/hello/environment
```

## Sobrescritura mediante variable de entorno

Detener el JAR con `Ctrl+C`. En la terminal desde la que se iniciará la aplicación:

```powershell
$env:APP_ENVIRONMENT = "valor desde variable de entorno"
java -jar .\target\quarkus-app\quarkus-run.jar
```

Desde otra terminal:

```powershell
Invoke-RestMethod http://localhost:8080/hello/environment
```

Detener el JAR con `Ctrl+C` y retirar la variable de esa sesión PowerShell:

```powershell
Remove-Item Env:APP_ENVIRONMENT
```

## Issue Tracker

Desde la raíz del repositorio:

```powershell
cd .\issue-tracker
.\mvnw.cmd quarkus:dev
```

En otra terminal:

```powershell
Invoke-RestMethod http://localhost:8080/hello/info
```

Detener Dev Mode con `Ctrl+C`. A continuación, en la terminal del Issue Tracker:

```powershell
.\mvnw.cmd test
.\mvnw.cmd package
java -jar .\target\quarkus-app\quarkus-run.jar
```

En otra terminal:

```powershell
Invoke-RestMethod http://localhost:8080/hello/info
```

Detener el JAR al terminar.
