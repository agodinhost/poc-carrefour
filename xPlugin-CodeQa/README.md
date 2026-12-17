# xPlugin-CodeQa

`xPlugin-CodeQa` is a reusable Gradle plugin. It sets the main Java build rules and adds quality tools to a project.

It does this:

- Applies the `java` plugin and sets Java 21.
- Sets UTF-8 for source files, resources and Javadoc.
- Adds Javadoc rules.
- Adds `mavenCentral()` as a repository.
- Adds Checkstyle (config: `config/checkstyle.xml`).
- Adds PMD (config: `config/pmd.xml`).
- Adds SpotBugs with the FindSecBugs plugin.
- Adds JaCoCo for test coverage and fails when line coverage is below 90%.
- Runs JUnit Platform for all tests and adds the JUnit launcher dependency.

Plugin id: `code-quality`

It also contains the `spring-service` plugin. Spring Boot modules apply it to import the shared OpenTelemetry and Spring Cloud Azure BOMs. The versions come from the project version catalog.

This repository also has:

- `xBOM-Java21/libs.versions.toml`: all dependency and plugin versions in one file. The `xBOM-Java21/` folder publishes it as a Maven artifact (`com.gec:xBOM-Java21`). Publish it with `./gradlew -p xBOM-Java21 publishToMavenLocal` or to Artifactory; the project imports it as an external dependency.
- `.github/workflows/ci.yml`: runs `./gradlew check` on every push and pull request.
- `.github/dependabot.yml`: checks for new dependency versions every week.
- Gradle build cache and parallel module builds in `gradle.properties`. Configuration cache is off because the Azure Functions plugin starts an external process at configuration time.

Tools and versions:

| Tool | Version |
| --- | --- |
| Checkstyle | 10.21.0 |
| PMD | 7.6.0 |
| SpotBugs | 4.8.6 |
| FindSecBugs | 1.14.0 |
| JaCoCo | 0.8.13 |
| Java | 21 |

There are two ways to use it in another project:

- [Option A: Use it locally with `includeBuild`](#option-a-use-it-locally-with-includebuild)
- [Option B: Publish it and import it as an external dependency](#option-b-publish-it-and-import-it-as-an-external-dependency)

---

## Option A: Use it locally with `includeBuild`

Use this when the project and `xPlugin-CodeQa` are in the same repository. This is how this project works today.

### Step 1: Copy the `xPlugin-CodeQa` folder

Copy the complete `xPlugin-CodeQa` folder into the root of the target project.

```text
my-project/
  xPlugin-CodeQa/
    config/
      checkstyle.xml
      pmd.xml
    settings.gradle
    build.gradle
    src/main/groovy/code-quality.gradle
    src/main/groovy/spring-service.gradle
  xBOM-Java21/libs.versions.toml
  settings.gradle
  build.gradle
  app/build.gradle
```

Keep the folder name `xPlugin-CodeQa`. The plugin finds its config files by this name. The included build also reads `xBOM-Java21/libs.versions.toml` from the target project.

### Step 2: Include the build in `settings.gradle`

Add this line to the target project `settings.gradle`:

```groovy
includeBuild 'xPlugin-CodeQa'
```

### Step 3: Load and apply the plugin in the root `build.gradle`

```groovy
plugins {
    // Load the plugin, but do not apply it to the root project.
    id 'code-quality' apply false
}

subprojects {
    // Apply the plugin to every module.
    apply plugin: 'code-quality'
}
```

If the project uses `group` and `version` from `gradle.properties`, keep them in `subprojects`:

```groovy
subprojects {
    group = project.groupId
    version = project.version
    apply plugin: 'code-quality'
}
```

### Step 4: Keep only project data in module build files

Each module keeps only what is specific to it:

- Spring Boot or Azure plugins.
- Dependencies.
- Azure Functions settings.

Remove from the modules:

- The `java` plugin block and Java toolchain.
- Java version properties.
- Javadoc settings.
- `processResources` encoding.
- `repositories`.
- `group` and `version`.
- `useJUnitPlatform()` in test tasks.
- The JUnit launcher dependency.

Put every dependency and plugin version in `xBOM-Java21/libs.versions.toml`:

```toml
[versions]
springBoot = "3.5.16"
springDependencyManagement = "1.1.7"
springCloudAzure = "6.6.0"
opentelemetry = "1.58.0"

[libraries]
springBootStarterWeb = { module = "org.springframework.boot:spring-boot-starter-web" }
springBootStarterTest = { module = "org.springframework.boot:spring-boot-starter-test" }

[plugins]
springBoot = { id = "org.springframework.boot", version.ref = "springBoot" }
springDependencyManagement = { id = "io.spring.dependency-management", version.ref = "springDependencyManagement" }
```

Example Spring Boot service module `build.gradle`:

```groovy
plugins {
    alias(libs.plugins.springBoot)
    alias(libs.plugins.springDependencyManagement)
    id 'spring-service'
}

dependencies {
    implementation project(':commons')
    implementation libs.springBootStarterWeb

    testImplementation libs.springBootStarterTest
}
```

The `spring-service` plugin imports the OpenTelemetry and Spring Cloud Azure BOMs once for all service modules. It needs these catalog versions: `opentelemetry` and `springCloudAzure`. The `code-quality` plugin adds `testRuntimeOnly 'org.junit.platform:junit-platform-launcher'` to all modules.

A module that uses the `api` configuration must still apply `java-library`:

```groovy
plugins {
    id 'java-library'
}
```

### Step 5: Run the checks

```bash
# Run Checkstyle, PMD, SpotBugs, tests, JaCoCo and the coverage limit check for all modules.
./gradlew check

# Run the checks for one module only.
./gradlew :api-lancamentos:check

# Generate the JaCoCo coverage report for one module.
./gradlew :api-lancamentos:jacocoTestReport
```

`check` fails when line coverage is below 90%. Change the limit in `xPlugin-CodeQa/src/main/groovy/code-quality.gradle` if needed.

Reports are written to each module:

```text
<module>/build/reports/checkstyle/main.html
<module>/build/reports/checkstyle/test.html
<module>/build/reports/pmd/main.html
<module>/build/reports/pmd/test.html
<module>/build/reports/spotbugs/main.html
<module>/build/reports/spotbugs/test.html
<module>/build/reports/jacoco/index.html
<module>/build/reports/tests/index.html
<module>/build/reports/index.html   # links to all reports of the module
```

---

## Option B: Publish it and import it as an external dependency

Use this when many projects must use the same plugin from a Maven repository.

The plugin is a normal Gradle plugin JAR. After you publish it, other projects apply it by id and version.

There are two differences from Option A:

1. The plugin must get the config files from inside its JAR, not from the `xPlugin-CodeQa/config` folder on disk.
2. The plugin needs a `group` and a `version`.

### Step 1: Copy the config files to the plugin resources

The files must be inside the plugin JAR. Copy them into `src/main/resources`:

```bash
mkdir -p xPlugin-CodeQa/src/main/resources
cp -r xPlugin-CodeQa/config xPlugin-CodeQa/src/main/resources/config
```

Check the result:

```bash
ls xPlugin-CodeQa/src/main/resources/config/checkstyle.xml
ls xPlugin-CodeQa/src/main/resources/config/pmd.xml
```

You can delete `xPlugin-CodeQa/config` after this if the files in `src/main/resources/config` are the only copy.

### Step 2: Change the config folder lookup in the plugin

Open `xPlugin-CodeQa/src/main/groovy/code-quality.gradle`.

Remove these lines:

```groovy
def qualityBuild = gradle.includedBuilds.find { it.name == 'xPlugin-CodeQa' }
def configDir = new File(qualityBuild.projectDir, 'config')
```

Put this code in their place. It extracts the config files from the JAR to the module build folder:

```groovy
// Folder with the tool config files.
// The files are in src/main/resources/config, so they are inside the plugin JAR.
def configDir = layout.buildDirectory.dir('quality-config').get().asFile

def extractConfig = { String name ->
    def target = new File(configDir, name)
    if (!target.exists()) {
        target.parentFile.mkdirs()
        this.class.getResourceAsStream("/config/$name").withCloseable { stream ->
            target.withOutputStream { out -> out << stream }
        }
    }
}

extractConfig 'checkstyle.xml'
extractConfig 'pmd.xml'
```

The Checkstyle and PMD blocks do not change. They still use:

```groovy
configFile = new File(configDir, 'checkstyle.xml')
ruleSetFiles = files(new File(configDir, 'pmd.xml'))
```

### Step 3: Add the publication setup

Edit `xPlugin-CodeQa/build.gradle`:

```groovy
// Builds the convention plugin 'code-quality' (src/main/groovy/code-quality.gradle).
plugins {
    id 'groovy-gradle-plugin'
    id 'maven-publish'
}

group = 'com.gec'
version = '1.0.0'

dependencies {
    implementation 'com.github.spotbugs.snom:spotbugs-gradle-plugin:6.2.0'
}
```

Change `group` and `version` to your values.

### Step 4: Publish to the local Maven repository (test)

This writes the plugin to your machine (`~/.m2/repository`). Use it to test before you publish to a shared repository.

From the target project root:

```bash
./gradlew -p xPlugin-CodeQa publishToMavenLocal
```

Check the result:

```bash
ls ~/.m2/repository/com/gec/code-quality/1.0.0/
```

### Step 5: Publish to a shared Maven repository

Add the repository to `xPlugin-CodeQa/build.gradle`:

```groovy
publishing {
    repositories {
        maven {
            name = 'companyRepo'
            url = uri('https://repo.example.com/releases')
            credentials {
                username = project.findProperty('repoUser')
                password = project.findProperty('repoPassword')
            }
        }
    }
}
```

Pass the credentials when you publish. Do not write passwords in the build file.

```bash
./gradlew -p xPlugin-CodeQa publish -PrepoUser=my-user -PrepoPassword=my-password
```

### Step 6: Use the plugin in the target project

Add the repository in `settings.gradle`. The `pluginManagement` block must be the first block in the file.

```groovy
pluginManagement {
    repositories {
        // Use this for tests with publishToMavenLocal.
        mavenLocal()

        // Use your shared repository in normal builds.
        maven {
            url = uri('https://repo.example.com/releases')
            credentials {
                username = providers.gradleProperty('repoUser').getOrNull()
                password = providers.gradleProperty('repoPassword').getOrNull()
            }
        }

        gradlePluginPortal()
        mavenCentral()
    }
}

rootProject.name = 'my-project'
include 'commons'
include 'app'
```

Load the plugin with the version in the root `build.gradle`:

```groovy
plugins {
    id 'code-quality' version '1.0.0' apply false
}

subprojects {
    apply plugin: 'code-quality'
}
```

Do not add `includeBuild 'xPlugin-CodeQa'` in this option. The plugin comes from the Maven repository.

### Step 7: Run the checks

```bash
./gradlew check
```

The reports have the same locations as in Option A.

When you change the plugin, increase `version` in `xPlugin-CodeQa/build.gradle` and publish again.

---

## Checkstyle and PMD config files

The config files are:

```text
xPlugin-CodeQa/config/checkstyle.xml
xPlugin-CodeQa/config/pmd.xml
```

To change a rule, edit the XML file. Run `./gradlew check` again.

Do not set `ignoreFailures = true` in the plugin. Fix the findings in the code instead.

## Notes

- Use Gradle 8.14 or newer and Java 21.
- `FindBugs` is discontinued. SpotBugs replaces it. FindSecBugs adds security rules to SpotBugs.
- In Option A, keep the folder name `xPlugin-CodeQa`. In Option B, the folder name does not matter after publishing.
- The `spring-service` plugin reads BOM versions from `xBOM-Java21/libs.versions.toml`. Keep that file in the target project, also when you publish `code-quality`.
- Keep credentials out of `build.gradle` and out of the repository.
