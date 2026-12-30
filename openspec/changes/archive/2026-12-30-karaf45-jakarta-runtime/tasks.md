## Tasks for osgi-configuration-mapper

Part of feature: **karaf45-jakarta-runtime**

# osgi-configuration-mapper (rank 1)

Change `karaf45-jakarta-runtime`. Build and test on JDK 21.

- [x] Apply findings F9 of `findings.md` of `karaf45-jakarta-spike` (archived in the superproject). `patches/osgi-configuration-mapper.patch` there shows the way; it is not production code
- [x] Run `python openspec/changes/karaf45-jakarta-runtime/convert-jakarta.py <module>` from the superproject, in a commit of its own (design D2, D3). The script was run first; the orchestrator makes the commits
- [x] Fix what is not mechanical: `Import-Package` ranges, SCR descriptors, library versions, changed APIs
- [x] Existing Pax Exam test passes on Karaf 4.5.1 (test-plan #TP-6). It did not run before (0 tests, on bare Felix); now it runs in a Karaf container
- [x] Set `<revision>` in `pom.xml` from 1.0.1 to 2.0.0, keep a `-SNAPSHOT` suffix if there is one (design D5)
- [x] The module build passes, with the command from the agent prompt

