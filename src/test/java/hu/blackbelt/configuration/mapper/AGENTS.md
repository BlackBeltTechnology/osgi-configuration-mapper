# AGENTS.md — `src/test/java/hu/blackbelt/configuration/mapper`

OSGi integration test of the templated configuration set.

| File | Purpose |
| --- | --- |
| `DefaultTemplatedConfigSetTest.java` | `@Before init` polls `configAdmin` for up to 30 s, in 100 ms steps, until `CONFIGURATION_COUNT` configurations exist. 9 `@Test` methods check properties of the generated configurations, for example `testTemplateWithExpressionPID` and `testConfigSetWithMultipleInstances`. |
