# OSGi Configuration Mapper - Project Documentation

## Project Overview


**Repository:** BlackBeltTechnology/osgi-configuration-mapper
**License:** Apache License 2.0
**Java Version:** 21
**Build System:** Maven 3.9.4 with Maven Wrapper (`./mvnw`)

1. Provides a centralized OSGi configuration management system using Freemarker templates
2. Monitors OSGi bundles at runtime for `.template` files and creates/updates configurations via `ConfigurationAdmin`
3. Supports three variable scopes (OSGi properties, environment variables, JVM system properties) with configurable precedence
4. Handles factory PID configurations and conditional component instantiation through XML extension files
5. Tracks configuration changes using SHA1 checksums to avoid unnecessary updates

## Code Instructions

1. First think through the problem, read the codebase for relevant files.
2. Before you make any major changes, check in with me and I will verify the plan.
3. Please every step of the way just give me a high level explanation of what changes you made.
4. Make every task and code change you do as simple as possible. We want to avoid making any massive or complex changes. Every change should impact as little code as possible. Everything is about simplicity.
5. Maintain a documentation file that describes how the architecture of the app works inside and out.
6. Never speculate about code you have not opened. If the user references a specific file, you MUST read the file before answering. Make sure to investigate and read relevant files BEFORE answering questions about the codebase. Never make any claims about code before investigating unless you are certain of the correct answer - give grounded and hallucination-free answers.
7. For implementation use TDD (Test-Driven Development): write or update tests first to define the expected behaviour, verify they fail, then write the minimal implementation to make them pass.
8. Use DRY (Don't Repeat Yourself): extract reusable logic into separate classes, utilities, or components. If the same pattern appears in multiple places, refactor it into a shared helper.

## Directory Structure

```
osgi-configuration-mapper/
├── src/
│   ├── main/
│   │   ├── java/hu/blackbelt/configuration/mapper/   # All source classes
│   │   ├── resources/configuration_mapper_v1.xsd      # XML schema for extensions
│   │   └── bindings/SkipElementProperties.xjc         # JAXB binding customizations
│   └── test/
│       ├── java/hu/blackbelt/configuration/mapper/    # PAX Exam integration tests
│       └── resources/config-templates/                # Test template fixtures
├── .github/workflows/                                 # CI/CD pipelines
├── .mvn/                                              # Maven wrapper config
├── pom.xml                                            # Build configuration
├── README.md                                          # User documentation
├── CONTRIBUTING.md                                    # Contributor guide
└── LICENSE.txt                                        # Apache 2.0 license
```

## Core Modules

This is a single-module project (packaging: `bundle`). All classes live in `hu.blackbelt.configuration.mapper`.

### OSGi Component Layer

| Class | Type | Purpose |
|-------|------|---------|
| `DefaultTemplatedConfigSet` | DS Component | Entry point. Activates on `configset-*.cfg`, wires ConfigurationAdmin, creates handler and tracker |
| `DefaultTemplatedConfigSetConfig` | @ObjectClassDefinition | OSGi MetaType config interface: `templatePath`, `envPrefix`, `variableScopePrecedence` |

### Core Logic Layer

| Class | Type | Purpose |
|-------|------|---------|
| `OsgiTemplatedConfigurationSetHandler` | Service | Processes templates, manages OSGi configurations via ConfigurationAdmin, SHA1 checksum tracking |
| `TemplateProcessor` | Service | Freemarker template engine, variable scope merging, conditional evaluation, PID resolution |
| `TemplateResourceBundleTracker` | BundleTracker | Monitors active bundles for template resources, triggers config processing on bundle changes |
| `ExtensibleBundleTracker<T>` | BundleTracker | Generic async bundle tracker with single-threaded executor to prevent platform thread leaks |

### Data Model

| Class | Type | Purpose |
|-------|------|---------|
| `ConfigurationEntry` | @Builder POJO | Represents a template + optional XML spec + optional instance name |
| `ConfigState` | Enum | Configuration states: `UNCHANGED`, `NEW`, `FOREIGN`, `CHECKSUMCHANGE` |
| `Utils` | Utility | SHA1 hashing, Dictionary-to-Map conversion, properties loading, PID parsing |

### Generated Code

| Source | Generator | Purpose |
|--------|-----------|---------|
| `configuration_mapper_v1.xsd` | JAXB (jaxb2-maven-plugin) | Generates `Components` and `ComponentType` classes for XML extension parsing |

## Technology Stack

### Core Technologies
- **OSGi Core 6.0.0** and **OSGi Compendium 6.0.0** — component model, ConfigurationAdmin, BundleTracker
- **OSGi Declarative Services** — @Component, @Activate, @Modified, @Deactivate, @Reference
- **OSGi MetaType** — @ObjectClassDefinition, @AttributeDefinition for config UI
- **Freemarker 2.3.28** — template processing engine
- **Jakarta XML Binding 4.0** — XML extension file parsing; the GlassFish implementation is named in the code, because the API lookup does not find it in Karaf 4.5
- **Google Guava 30.0-jre** — ImmutableMap, CaseFormat, Ordering, collection utilities
- **Lombok 1.18.48** — @Slf4j, @SneakyThrows, @Builder, @Getter

### Build & Quality
- **Maven 3.9.4** with Maven Wrapper
- **maven-bundle-plugin 6.0.0** (Felix) — OSGi bundle packaging and manifest generation
- **jaxb2-maven-plugin 3.1.0** — XSD-to-Java code generation
- **flatten-maven-plugin 1.2.7** — CI-friendly `${revision}` versioning
- **JaCoCo 0.8.16** — code coverage
- **SonarQube Maven Plugin 3.9.1.2184** — static analysis
- **JUnit Jupiter 5.6.2** — test framework
- **PAX Exam 4.13.5** — OSGi integration testing in Apache Karaf 4.5.1 (JUnit 4 test, run by the JUnit Vintage engine)
- **Mockito 5.25.0** — mocking
- **Hamcrest 1.3** — assertion matchers

## Build Commands

```bash
# Full build (compile, test, package as OSGi bundle, install to local repo)
mvn clean install

# Run tests only (they need the packaged bundle, so they run in the integration-test phase)
mvn clean verify

# Run a single test class
mvn verify -Dtest=DefaultTemplatedConfigSetTest

# Skip tests
mvn clean install -DskipTests

# Build with artifact signing
mvn clean install -Psign-artifacts

# Deploy to Nexus (judong)
mvn clean deploy -Prelease-judong

# Deploy to Maven Central
mvn clean deploy -Prelease-central
```

> **Note:** The Maven wrapper (`./mvnw`) is available and configured with JVM options: `-Xms1024m -Xmx2048m -Dfile.encoding=UTF-8`.

### Maven Profiles

| Profile | Purpose |
|---------|---------|
| `modules` | Default active profile (controlled by `skipModules` property) |
| `sign-artifacts` | GPG-sign artifacts for release (uses `sign-maven-plugin`) |
| `release-dummy` | Deploy to local `/tmp/` filesystem for testing |
| `release-judong` | Deploy to Judong Nexus repository |
| `release-central` | Deploy to Maven Central via Sonatype OSSRH |
| `generate-github-asciidoc-diagrams` | Generate diagram images from AsciiDoc files |
| `update-source-code-license` | Update Apache 2.0 license headers on all source files |

## Key Configuration Files

| File | Purpose |
|------|---------|
| `pom.xml` | Build config, dependencies, profiles, plugin management |
| `src/main/resources/configuration_mapper_v1.xsd` | XML schema for extension files (factory PIDs, conditions) |
| `src/main/bindings/SkipElementProperties.xjc` | JAXB binding customization for XSD code generation |
| `.mvn/jvm.config` | JVM options for Maven build (`-Xms1024m -Xmx2048m`) |
| `.mvn/extensions.xml` | Maven build extensions (Tycho Pomless, Maven Wagon) |
| `.github/workflows/build.yml` | Main CI/CD pipeline |

## Development Environment

**Required:**
- Java 21 JDK
- Maven 3.9.4+ (or use `./mvnw`)

**Recommended IDE settings:**
- Disable Java auto-formatting (project does not enforce a formatter)
- Disable auto-organize imports
- Enable Maven source download
- Exclude `target/` from indexing

## Git Workflow

- **Main Branch:** `develop`
- **Release Branch:** `master` (latest released version)
- **Versioning:** CI-friendly `${revision}` property, currently `2.0.0-SNAPSHOT`
- **Branch naming:** `feature/JNG-xxx_description`, `bugfix/JNG-xxx_description`, `release/X.Y.Z`
- **Commit rule:** Every commit must reference a JIRA ticket (`JNG-xxx`)
- See [CIFLOW.md](.github/CIFLOW.md) for detailed workflow diagrams

## Important Notes

1. This project produces an OSGi **bundle** (not a regular JAR). The `maven-bundle-plugin` generates the OSGi manifest with proper `Import-Package` and `Export-Package` headers.
2. JAXB classes are **generated** during `generate-sources` phase from `configuration_mapper_v1.xsd`. Do not edit files in `target/generated-sources/jaxb/`.
3. Lombok's `delombok` runs during `generate-sources` to produce de-sugared source for Javadoc generation.
4. Tests are **OSGi integration tests** using PAX Exam — they install the packaged bundle into a real Karaf container (unpacked to `target/exam/`). They require `--add-opens` JVM flags (configured in surefire plugin).
5. Sensitive configuration values (keys containing "password" or "secret") are automatically masked in log output.
6. The `ExtensibleBundleTracker` uses a single-threaded executor to avoid leaking platform threads during bundle event processing.

## Related Documentation

- [README.md](README.md) — User-facing documentation with architecture diagrams
- [CONTRIBUTING.md](CONTRIBUTING.md) — Contributor guide and build instructions
- [.github/CIFLOW.md](.github/CIFLOW.md) — CI/CD workflow and branching strategy
- [LICENSE.txt](LICENSE.txt) — Apache License 2.0

<!-- dox-doctrine -->
## Documentation Update Protocol (WRITE discipline)

Per-directory `AGENTS.md` files form a tree. Each directory `AGENTS.md` is the
per-file record for the files in that directory. This module-root `AGENTS.md`
holds doctrine + architecture pointers only — never a per-file index.

**Keep the root lean.** This file loads into every agent turn — every byte costs
tokens on every turn. A verbose root file buries the rules the model must follow
(signal dilution) and measurably degrades adherence; a lean file keeps doctrine
salient. Default assumption: your update does NOT belong in the root — route it
by the table below.

**Route every doc update by kind:**

| Kind of update | Goes in |
|---|---|
| New file in a directory, or its per-file detail / change history | Nearest directory `AGENTS.md`. Add a `` | `<basename>` | <purpose> | `` row, path-alphabetical. |
| Data flow, protocol, architecture rationale | `docs/architecture.md` or a `docs/<topic>.md` |
| End-user / developer setup | `README.md` |
| Cross-cutting rule every agent needs every turn (rare) | this module-root `AGENTS.md` |

**Read before editing (chain walk).** Before editing a file, read the nearest
`AGENTS.md` chain root→leaf so you know the file's recorded purpose, contracts,
and change history. Do not edit blind.

**Update after editing (closeout pass).** After changing a file, update its row
in the nearest directory `AGENTS.md`: find the file's row, update its purpose in
place; if absent, add it in path-alphabetical order. New directory → scaffold
its `AGENTS.md`. One row per file. The purpose carries a one-line summary, key
exported symbols, contracts/invariants, and `See change: <id>` history.

**Row style (caveman).** Short declarative fragments. Drop articles. Subject →
verb → object, present tense. One fact per row. Prefer concrete tokens (paths,
symbols, env vars) over prose. Keep identifiers verbatim.

**Size rule — split an over-large directory `AGENTS.md` file-based.** pi
auto-injects a directory `AGENTS.md` on every turn when cwd sits at/below it, so
an over-large directory `AGENTS.md` is not supported. Split it file-based: a row
exceeding the length threshold promotes to a per-file `<File>.AGENTS.md`
sidecar carrying that file's full detail (including every `See change:`). The
sidecar is pull-only — its name is not `AGENTS.md`, so pi never auto-injects it
— yet it stays search-indexed (`agents` doc_type). The directory `AGENTS.md`
keeps a one-line summary plus a `→ see `<File>.AGENTS.md`` pointer. Rows within
the threshold stay verbatim (lossless).

## Finding docs (READ discipline)

`kb_*` tools are faster and cheaper than raw search — they return a one-line
purpose + key exports per file, not raw bytes. **This fires on the ACTION, not
the intent** — before you `grep`/`rg` for a symbol, `cat`/read a file to learn
what it does, or chase an import, the kb call goes first. It fires **even
mid-task when you already know the file**; knowing the file does not exempt you.
When your reflex is the left column, run the right column instead:

| You're about to… | Do this FIRST instead |
|---|---|
| `grep -rn "SymbolName" src/` — find where a fn / type / const lives | `kb_search --doc-type agents "SymbolName"` — tree indexes key exports per file |
| `grep -rn "feature\|topic" src/` — how does X work / where's X handled | `kb_search "feature topic"` |
| `cat` / read a file just to learn its purpose before editing | `kb agents <path>` — one-line purpose + exports + change history |
| chase imports / callers across files | `kb_neighbors <path\|heading>` |
| read one doc section in full | `kb_get <path> <section>` |

**Fall-through (explicit):** if the kb call returns nothing relevant, `rg` /
source read is allowed — then add the missing directory `AGENTS.md` row per the
WRITE discipline. kb does NOT replace grep; it goes first.

<!-- dox-check -->
## Pull request check for `AGENTS.md` rows

Which files need a row: files in a directory that has an `AGENTS.md`. Files in the repository root need none, and files
in an existing directory without an `AGENTS.md` need none until it gets one; never add them to this file. A new source
directory gets its own `AGENTS.md`. Without the `kb_*` tools, search with `rg` and read the files directly.

`.github/workflows/dox.yml` reports on a pull request: a changed file whose row was not updated, a deleted file that still
has a row, and in `src/` also a new file without a row, a new directory without an `AGENTS.md`, and a new row that
names a missing file. It does not ask for changes to `pom.xml` rows. With `--mode warn` in the workflow it only reports, with `--mode fail` it fails the pull request.
Run it before you push: `python3 .github/scripts/check-dox.py --base origin/develop` (`origin/master` in a repository
without `develop`).

Rows still right after the change? End a commit message with an empty line and then this line:
`Dox-Unchanged: <reason>`
It counts for every unchanged row of the pull request, so read them all first.
