## ADDED Requirements

### Requirement: Karaf 4.5 runtime with Jakarta XML Binding

The bundle SHALL run on Apache Karaf 4.5 and SHALL read XML extension files with Jakarta XML Binding 4 (`jakarta.xml.bind`), using the implementation that is part of Karaf. It SHALL NOT import `javax.xml.bind`.

#### Scenario: Bundle starts on Karaf 4.5
- **GIVEN** Karaf 4.5.1 with the `scr` feature, Guava and Freemarker, and no additional JAXB bundle
- **WHEN** the bundle is installed and a `configset` configuration is present
- **THEN** the bundle resolves and the `DefaultTemplatedConfigSet` component activates

#### Scenario: XML extension file is read on Karaf 4.5
- **GIVEN** the bundle is active on Karaf 4.5.1
- **WHEN** a bundle with a template and its XML extension file becomes ACTIVE
- **THEN** the factory PIDs and conditions of the XML extension file are applied to the created configurations
