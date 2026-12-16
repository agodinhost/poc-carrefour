# xCatalog-Java21

This folder holds the shared list of dependency and plugin versions for Java 21 projects.
The file is `libs.versions.toml`.

The folder builds that file into a Maven package.
The package goes to the corporation Artifactory.
Projects import the package as an external dependency. They do not copy the file.

Coordinates:

```text
com.gec:xCatalog-Java21:1.0.0
```

- Group: `com.gec`
- Artifact: `xCatalog-Java21`
- Version: `1.0.0`

Change the version in `xCatalog-Java21/build.gradle` when the catalog content changes.

---

## 1. Publish the catalog to Artifactory

### Step 1: Set your Artifactory properties

Put these three lines in `~/.gradle/gradle.properties` (your machine only):

```properties
artifactoryUrl=https://artifactory.example.com/artifactory/libs-release
artifactoryUser=your-user
artifactoryPassword=your-password-or-token
```

Replace the URL with your corporation Artifactory URL.
Do not commit `gradle.properties` with real passwords to the repository.
Use a token instead of your password if Artifactory supports it.

You can also pass the values on the command line for one build:

```bash
./gradlew -p xCatalog-Java21 publish \
  -PartifactoryUrl=https://artifactory.example.com/artifactory/libs-release \
  -PartifactoryUser=your-user \
  -PartifactoryPassword=your-token
```

### Step 2: Run the publish task

Run this from the project root:

```bash
./gradlew -p xCatalog-Java21 publish
```

The task does four things:

1. Reads `xCatalog-Java21/libs.versions.toml`.
2. Generates the package files: `.toml`, `.pom` and `.module`.
3. Uploads the files to Artifactory.
4. Artifactory becomes the source for every consumer project.

If `artifactoryUrl` is not set, Gradle does not try to upload anything.
This lets the build run on a machine without Artifactory access.

### Step 3: Test before you publish (optional)

To test the package on your machine only:

```bash
./gradlew -p xCatalog-Java21 publishToMavenLocal
```

This copies the package to `~/.m2/repository/com/gec/xCatalog-Java21/1.0.0/`.
It does not touch Artifactory and other people cannot see it.

---

## 2. Import the catalog in a project

In the consumer project `settings.gradle`:

```groovy
dependencyResolutionManagement {
    repositories {
        mavenCentral()

        maven {
            name = 'artifactory'
            url = uri(providers.gradleProperty('artifactoryUrl').get())
            credentials {
                username = providers.gradleProperty('artifactoryUser').orNull
                password = providers.gradleProperty('artifactoryPassword').orNull
            }
        }
    }

    versionCatalogs {
        libs {
            from('com.gec:xCatalog-Java21:1.0.0')
        }
    }
}

rootProject.name = 'my-service'

include 'api'
include 'worker'
```

The consumer project also needs the same three Artifactory properties in
its `~/.gradle/gradle.properties` or in CI secrets.

After this, every module can use the `libs` accessors.
You do not copy `libs.versions.toml` into the consumer project.

---

## 3. Real examples

### Example: a complete module `build.gradle`

This is a real service module, like `api-lancamentos` in this repository:

```groovy
plugins {
    alias(libs.plugins.springBoot)
    alias(libs.plugins.springDependencyManagement)
    id 'spring-service'
}

dependencies {
    // Shared library from this repository (package com.gec.commons).
    implementation project(':commons')

    // Spring Boot starters.
    implementation libs.springBootStarterWeb
    implementation libs.springBootStarterActuator

    // Azure App Configuration and Azure Monitor (OpenTelemetry).
    implementation libs.springCloudAzureStarterAppconfigurationConfig
    implementation libs.springCloudAzureStarterMonitor

    // Cosmos DB: SDK v4 and Spring Data Cosmos.
    implementation libs.azureCosmos
    implementation libs.springCloudAzureStarterDataCosmos

    // Structured JSON logs.
    implementation libs.logstashLogbackEncoder

    // OpenAPI 3 docs and Swagger UI.
    implementation libs.springdocOpenapiStarterWebmvcUi

    // Jackson modules.
    implementation libs.jacksonAnnotations
    implementation libs.jacksonDatabind
    implementation libs.jacksonDatatypeJsr310
    implementation libs.jacksonModuleBlackbird

    testImplementation libs.springBootStarterTest
}
```

### Example: the Azure Functions worker

```groovy
plugins {
    alias(libs.plugins.azureFunctions)
}

dependencies {
    implementation project(':commons')
    implementation libs.azureFunctionsJavaLibrary
    implementation libs.azureCosmos

    testImplementation platform(libs.springBootDependencies)
    testImplementation libs.springBootStarterTest
}
```

### Example: a plain Java library (no Spring)

```groovy
plugins {
    id 'java-library'
}

dependencies {
    api libs.jacksonAnnotations
    api libs.jacksonDatabind
    api libs.jacksonDatatypeJsr310
    api libs.jacksonModuleBlackbird
    api libs.slf4jApi
    api libs.jakartaValidationApi

    testImplementation platform(libs.springBootDependencies)
    testImplementation libs.springBootStarterTest
    testImplementation libs.jakartaAnnotationApi
    testRuntimeOnly libs.hibernateValidator
    testRuntimeOnly libs.jakartaEl
}
```

### Example: read a version in a script

You can read a version value from the catalog in a convention plugin or a build script:

```groovy
def otelVersion = libs.versions.opentelemetry.get().requiredVersion
def azureVersion = libs.versions.springCloudAzure.get().requiredVersion
```

This is how `spring-service.gradle` imports the OpenTelemetry and Spring Cloud Azure BOMs.

### Example: import a single BOM

A BOM is a list of versions managed together. Load it with `platform(...)`:

```groovy
dependencies {
    implementation platform(libs.opentelemetryBom)
    implementation platform(libs.springCloudAzureDependencies)
}
```

---

## 4. Add a new dependency

1. Open `xCatalog-Java21/libs.versions.toml`.
2. Add the version to `[versions]`.
3. Add the library to `[libraries]` with `version.ref`.
4. Change the catalog version in `xCatalog-Java21/build.gradle` if needed.
5. Publish to Artifactory again.

```toml
[versions]
resilience4j = "2.2.0"

[libraries]
resilience4jCircuitBreaker = { module = "io.github.resilience4j:resilience4j-spring-boot3", version.ref = "resilience4j" }
```

```groovy
dependencies {
    implementation libs.resilience4jCircuitBreaker
}
```

In consumer projects, update the version in `settings.gradle` when you publish a new catalog version:

```groovy
from('com.gec:xCatalog-Java21:1.1.0')
```

---

## 5. Changes in this repository

This repository itself uses the same external package.
`settings.gradle` imports `com.gec:xCatalog-Java21:1.0.0`.
For local work, publish to the local Maven repository first:

```bash
./gradlew -p xCatalog-Java21 publishToMavenLocal
./gradlew check
```

In CI, the workflow `.github/workflows/ci.yml` publishes the catalog to the local Maven
repository before it runs `./gradlew check`.
In a corporation CI, replace that step with publishing to Artifactory, or read the catalog
from Artifactory directly.

`xPlugin-CodeQa` is a separate included build. It reads `xCatalog-Java21/libs.versions.toml`
from this repository so its BOM versions match the project.

---

## Good practices

- **Artifactory is the source.** Follow this order: change `libs.versions.toml` -> publish to Artifactory -> update the version in consumer `settings.gradle`.
- **Never overwrite a published version.** Artifactory release repositories do not allow changes to an existing version. Publish a new version instead (`1.0.0`, `1.1.0`, `1.1.1`).
  If someone changed a version by mistake, bump the catalog version.
- **Use one version number for the whole catalog.** The catalog is one package, so it has one version. Do not version each library separately in the package name.
- **One source of truth.** Keep every version in `xCatalog-Java21/libs.versions.toml` only.
  Do not put version numbers in module `build.gradle` files.
- **Use `version.ref`.** Write a version once in `[versions]` and point to it from `[libraries]`.
- **Use `platform(...)` for a BOM.** Do not add a BOM as `implementation` by mistake.
- **Keep credentials out of Git.** Use `~/.gradle/gradle.properties` locally and CI secrets in the pipeline.
  Do not name the password property in a committed `gradle.properties`.
- **Align Java versions.** The catalog is for Java 21. Keep `toolchain { languageVersion = JavaLanguageVersion.of(21) }` in the consumers.
- **Do not use snapshots for shared catalogs.** Use versions such as `1.0.0`. Snapshots change under the consumer's feet.
- **Publish from CI, not from one person's laptop.** A CI job that runs the publish task makes the release repeatable and gives a clear history in Artifactory.
- **Test after a publish.** Run `./gradlew :commons:compileJava` or `./gradlew check` in a consumer. A bad catalog fails before any module compiles.
- **Keep the README and the TOML in step.** When you add a library, add a short line in the project change notes.

---

## Common errors

| Symptom | Cause | Fix |
| --- | --- | --- |
| `Could not find com.gec:xCatalog-Java21:1.0.0` | The catalog is not in Artifactory, or the repository URL or credentials are wrong. | Publish the catalog. Check the URL and your Artifactory user or token. |
| `401 Unauthorized` or `403 Forbidden` | Artifactory rejected the user or the token. | Check `artifactoryUser` and `artifactoryPassword`. Use a token with upload rights. |
| The build still uses an old version | The consumer still points to an old version, or the publish task was not run. | Publish the catalog, then update `from('com.gec:xCatalog-Java21:...')` in consumer `settings.gradle`. |
| `Unresolved reference: libs` in a module | `settings.gradle` does not import the catalog. | Add the `versionCatalogs { libs { from(...) } }` block. |
| A new alias does not exist | The alias is misspelled, or the consumer points to an old catalog version. | Check the alias in `libs.versions.toml`. Publish a new version. Update the consumer. |
| `Cannot publish over existing version` | You tried to publish the same version again to a release repository. | Change the version in `xCatalog-Java21/build.gradle` and publish again. |
