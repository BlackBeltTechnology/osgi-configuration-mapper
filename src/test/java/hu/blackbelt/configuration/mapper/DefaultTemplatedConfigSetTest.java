package hu.blackbelt.configuration.mapper;

/*-
 * #%L
 * OSGi Configuration mapper
 * %%
 * Copyright (C) 2018 - 2023 BlackBelt Technology
 * %%
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 * #L%
 */

import lombok.extern.slf4j.Slf4j;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.ops4j.pax.exam.Configuration;
import org.ops4j.pax.exam.Option;
import org.ops4j.pax.exam.junit.PaxExam;
import org.ops4j.pax.exam.spi.reactors.ExamReactorStrategy;
import org.ops4j.pax.exam.spi.reactors.PerClass;
import org.osgi.framework.InvalidSyntaxException;
import org.osgi.service.cm.ConfigurationAdmin;

import javax.inject.Inject;
import java.io.File;
import java.io.IOException;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collector;
import java.util.stream.Collectors;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.*;
import static org.ops4j.pax.exam.CoreOptions.*;
import static org.ops4j.pax.exam.cm.ConfigurationAdminOptions.newConfiguration;
import static org.ops4j.pax.exam.karaf.options.KarafDistributionOption.*;

@RunWith(PaxExam.class)
@ExamReactorStrategy(PerClass.class)
@Slf4j
public class DefaultTemplatedConfigSetTest {

    private static final String CONFIGSET_PID = "configset";
    private static final int CONFIGURATION_COUNT = 12;
    private static final String VALUE1_VALUE = "contextVar1TemplateDefault";
    private static final String VALUE2_VALUE = "var2FromSystem";
    private static final String VALUE3_VALUE = "var3FromOsgi";
    private static final String KARAF_VERSION = System.getProperty("karafVersion");
    private static final String KARAF_HOME = "/karaf";
    private static final String TEST_CONFIG1_FACTORY_PID = "test1.config";
    private static final String TEST_CONFIG1_INSTANCE = "tst";
    private static final String TEST_CONFIG2_FACTORY_PID = "test2.config";
    private static final String TEST_CONFIG3_FACTORY_PID = "test3.config";
    private static final String TEST_CONFIG4_FACTORY_PID = "test4.config";
    private static final String TEST_CONFIG5_FACTORY_PID = "test5.config";
    private static final String TEST_CONFIG6_FACTORY_PID = "test6.config";
    private static final String TEST_CONFIG7_FACTORY_PID = "test7.config";
    private static final String TEST_CONFIG7_INSTANCE_PID = "T7";
    private static final String TEST_CONFIG8_FACTORY_PID = "test8.config";
    public static final String SYSTEM_VARIABLE = "systemVariable";

    @Inject
    private ConfigurationAdmin configAdmin;

    @Configuration
    public Option[] config() {
        return options(
                karafDistributionConfiguration()
                        .frameworkUrl(maven("org.apache.karaf", "apache-karaf").type("zip").versionAsInProject())
                        .karafVersion(KARAF_VERSION)
                        .unpackDirectory(new File("target", "exam"))
                        .useDeployFolder(false),
                keepRuntimeFolder(),
                configureConsole().ignoreLocalConsole(),

                systemProperty("KARAF_HOME").value(KARAF_HOME),
                systemProperty(SYSTEM_VARIABLE).value(SYSTEM_VARIABLE),
                systemProperty("contextVar2").value(VALUE2_VALUE),

                environment("PREFIX_ENV=testFromEnv"),
                environment("ANOTHER_ENV=testFromAnotherEnv"),

                // JAXB is part of Karaf
                features(maven("org.apache.karaf.features", "standard").classifier("features").type("xml").versionAsInProject(), "scr"),

                // Dependencies
                mavenBundle("com.google.guava", "failureaccess", "1.0.3"),
                mavenBundle("com.google.guava", "guava", "33.4.8-jre"),
                mavenBundle("org.apache.servicemix.bundles", "org.apache.servicemix.bundles.freemarker", "2.3.33_1"),

                bundle(new File(System.getProperty("bundleFile")).toURI().toString()),

                newConfiguration(CONFIGSET_PID)
                        .put("templatePath", "/config-templates")
                        .put("envPrefix", "PREFIX_")
                        .put("contextBool", "true")
                        .put("context3Bool", "true")
                        .put("context4Bool", "false")
                        .put("context5aBool", "true")
                        .put("context5bBool", "false")
                        .put("context5cBool", "true")
                        .put("context6Bool", "true")
                        .put("contextVar3", VALUE3_VALUE)
                        .put("template7FactoryPid", TEST_CONFIG7_INSTANCE_PID)
                        .put("context7Bool", "true")

                        .asOption(),

                mavenBundle("org.apache.servicemix.bundles", "org.apache.servicemix.bundles.hamcrest", "1.3_1"));
    }

    List<org.osgi.service.cm.Configuration> configurations;

    @Before
    public void init() throws IOException, InvalidSyntaxException, InterruptedException {
        // Templates are processed asynchronously after the start of the bundles.
        final long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(30);
        do {
            configurations = listConfigurations();
            if (configurations.size() >= CONFIGURATION_COUNT) {
                break;
            }
            Thread.sleep(100);
        } while (System.nanoTime() < deadline);

        configurations.stream().forEach(cfg -> LOGGER.info(" - {} CFG: {}", cfg.getPid(), cfg.getProperties()));
    }

    private List<org.osgi.service.cm.Configuration> listConfigurations() throws IOException, InvalidSyntaxException {
        // Karaf has configurations of its own.
        final org.osgi.service.cm.Configuration[] result = configAdmin.listConfigurations(
                "(|(service.pid=" + CONFIGSET_PID + ")(__osgi_templated_config_name=*))");
        return result != null ? Arrays.asList(result) : Collections.emptyList();
    }

    @Test
    public void testAllConfigSets() {
        assertThat(configurations.size(), equalTo(CONFIGURATION_COUNT));
    }

    @Test
    public void testDefaultTemplatedConfigSet() {
        final org.osgi.service.cm.Configuration testConfig = configurations.stream()
                .filter(cfg -> cfg.getPid().startsWith(TEST_CONFIG1_FACTORY_PID))
                .collect(singletonCollector());

        assertThat(testConfig, notNullValue());

        assertThat(testConfig.getProperties().get("env"), equalTo("testFromEnv"));
        assertThat(testConfig.getProperties().get("anotherEnv"), equalTo("testFromAnotherEnv"));
        assertThat(testConfig.getProperties().get(SYSTEM_VARIABLE), equalTo(SYSTEM_VARIABLE));

        assertThat(testConfig.getProperties().get("value1"), equalTo(VALUE1_VALUE));
        assertThat(testConfig.getProperties().get("value2"), equalTo(VALUE2_VALUE));
        assertThat(testConfig.getProperties().get("value3"), equalTo(VALUE3_VALUE));
        assertThat(testConfig.getProperties().get("workDir"), equalTo(KARAF_HOME + "/test"));
        assertThat(testConfig.getProperties().get("service.factoryPid"), equalTo(TEST_CONFIG1_FACTORY_PID));
        assertThat(testConfig.getProperties().get("__osgi_templated_config_name"), equalTo(TEST_CONFIG1_FACTORY_PID + "-" + TEST_CONFIG1_INSTANCE));
    }

    @Test
    public void testConfigSetWithoutXML() {
        final org.osgi.service.cm.Configuration test2Config = configurations.stream()
                .filter(cfg -> cfg.getPid().startsWith(TEST_CONFIG2_FACTORY_PID))
                .collect(singletonCollector());

        assertThat(test2Config, notNullValue());
    }

    @Test
    public void testConfigSetWithoutXMLWithInstanceName() {
        final org.osgi.service.cm.Configuration test8Config = configurations.stream()
                .filter(cfg -> cfg.getPid().startsWith(TEST_CONFIG8_FACTORY_PID))
                .collect(singletonCollector());

        assertThat(test8Config, notNullValue());
    }

    @Test
    public void testEnabledConfigSetWithoutFactoryPID() {
        final org.osgi.service.cm.Configuration test3Config = configurations.stream()
                .filter(cfg -> cfg.getPid().startsWith(TEST_CONFIG3_FACTORY_PID))
                .collect(singletonCollector());

        assertThat(test3Config, notNullValue());
    }

    @Test
    public void testDisabledConfigSetWithoutFactoryPID() {
        final int test4ConfigSize = configurations.stream()
                .filter(cfg -> cfg.getPid().startsWith(TEST_CONFIG4_FACTORY_PID))
                .collect(Collectors.toList()).size();

        assertThat(test4ConfigSize, equalTo(0));
    }

    @Test
    public void testConfigSetWithMultipleInstances() {
        final int test5ConfigSize = configurations.stream()
                .filter(cfg -> cfg.getPid().startsWith(TEST_CONFIG5_FACTORY_PID))
                .collect(Collectors.toList()).size();

        assertThat(test5ConfigSize, equalTo(3));

        configurations.stream()
                .filter(cfg -> cfg.getPid().startsWith(TEST_CONFIG5_FACTORY_PID))
                .forEach(cfg -> assertThat(((String)cfg.getProperties().get("__osgi_templated_config_name")), endsWith(((String)cfg.getProperties().get("name")).toLowerCase())));
    }

    @Test
    public void testTemplateWithoutFactoryPID() {
        final org.osgi.service.cm.Configuration test6Config = configurations.stream()
                .filter(cfg -> cfg.getPid().startsWith(TEST_CONFIG6_FACTORY_PID))
                .collect(singletonCollector());

        assertThat(test6Config, notNullValue());
        assertThat(test6Config.getProperties().get("name"), equalTo("TEST6"));
    }

    @Test
    public void testTemplateWithExpressionPID() {
        final org.osgi.service.cm.Configuration test7aConfig = configurations.stream()
                .filter(cfg -> cfg.getPid().startsWith(TEST_CONFIG7_FACTORY_PID) && ((String)cfg.getProperties().get("__osgi_templated_config_name")).endsWith("-a"))
                .collect(singletonCollector());

        assertThat(test7aConfig, notNullValue());
        assertThat(test7aConfig.getProperties().get("name"), equalTo("TEST7-A"));

        final org.osgi.service.cm.Configuration test7DefaultConfig = configurations.stream()
                .filter(cfg -> cfg.getPid().startsWith(TEST_CONFIG7_FACTORY_PID) && ((String)cfg.getProperties().get("__osgi_templated_config_name")).equals(TEST_CONFIG7_FACTORY_PID))
                .collect(singletonCollector());

        assertThat(test7DefaultConfig, notNullValue());
        assertThat(test7DefaultConfig.getProperties().get("name"), equalTo("TEST7"));
        assertThat(test7DefaultConfig.getProperties().get("instance"), equalTo(TEST_CONFIG7_INSTANCE_PID));

        final org.osgi.service.cm.Configuration test7ExpressionConfig = configurations.stream()
                .filter(cfg -> cfg.getPid().startsWith(TEST_CONFIG7_FACTORY_PID) && ((String)cfg.getProperties().get("__osgi_templated_config_name")).endsWith("-" + TEST_CONFIG7_INSTANCE_PID))
                .collect(singletonCollector());

        assertThat(test7ExpressionConfig, notNullValue());
        assertThat(test7ExpressionConfig.getProperties().get("name"), equalTo("TEST7"));
        assertThat(test7ExpressionConfig.getProperties().get("instance"), equalTo(TEST_CONFIG7_INSTANCE_PID));
        assertThat((String)test7ExpressionConfig.getProperties().get("service.pid"), startsWith(TEST_CONFIG7_FACTORY_PID + "."));
    }

    public static <T> Collector<T, ?, T> singletonCollector() {
        return Collectors.collectingAndThen(
                Collectors.toList(),
                list -> {
                    if (list.size() != 1) {
                        throw new IllegalStateException();
                    }
                    return list.get(0);
                }
        );
    }
}
