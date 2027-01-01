## Context

Part of feature: **karaf45-jakarta-runtime**

## Upstream Changes

## Upstream Module Changes

### cxf-jaxrs-application-manager

**API Surface:**

- `src/main/java/hu/blackbelt/jaxrs/CxfServerManager.java: public void startApplication(final Long applicationId, final Application application, final Bundle registeringBundle, final List<Object> providers)`

- `src/main/java/hu/blackbelt/jaxrs/osgi/BundleDelegatingClassLoader.java: public class BundleDelegatingClassLoader extends ClassLoader`

- `src/main/java/hu/blackbelt/jaxrs/osgi/BundleDelegatingClassLoader.java: @Override`

- `src/main/java/hu/blackbelt/jaxrs/osgi/BundleDelegatingClassLoader.java: @Override`

- `src/main/java/hu/blackbelt/jaxrs/osgi/BundleDelegatingClassLoader.java: @Override`

- `src/main/java/hu/blackbelt/jaxrs/osgi/BundleDelegatingClassLoader.java: @Override`

- `src/main/java/hu/blackbelt/jaxrs/osgi/BundleDelegatingClassLoader.java: public Bundle getBundle()`

- `src/main/java/hu/blackbelt/jaxrs/osgi/CXFExtensionBundleListener.java: @Override`

- `src/main/java/hu/blackbelt/jaxrs/osgi/CXFExtensionBundleListener.java: public void bundleChanged(BundleEvent event)`

- `src/main/java/hu/blackbelt/jaxrs/osgi/CXFExtensionBundleListener.java: @Override`

- `src/main/java/hu/blackbelt/jaxrs/osgi/CXFExtensionBundleListener.java: public Object load(ClassLoader cl, Bus b)`

- `src/main/java/hu/blackbelt/jaxrs/osgi/CXFExtensionBundleListener.java: @Override`

- `src/main/java/hu/blackbelt/jaxrs/osgi/CXFExtensionBundleListener.java: @Override`

- `src/main/java/hu/blackbelt/jaxrs/osgi/CXFExtensionBundleListener.java: public Extension cloneNoObject()`

- `src/main/java/hu/blackbelt/jaxrs/osgi/CxfOsgiActivator.java: public class CxfOsgiActivator implements BundleActivator`

- `src/main/java/hu/blackbelt/jaxrs/osgi/CxfOsgiActivator.java: @Override`

- `src/main/java/hu/blackbelt/jaxrs/osgi/CxfOsgiActivator.java: public void start(BundleContext context)`

- `src/main/java/hu/blackbelt/jaxrs/osgi/CxfOsgiActivator.java: @Override`

- `src/main/java/hu/blackbelt/jaxrs/osgi/CxfOsgiActivator.java: public void stop(BundleContext context)`

- `src/main/java/hu/blackbelt/jaxrs/osgi/HttpServiceTrackerCust.java: @Override`

- `src/main/java/hu/blackbelt/jaxrs/osgi/HttpServiceTrackerCust.java: public void removedService(ServiceReference<HttpService> reference, HttpService service)`

- `src/main/java/hu/blackbelt/jaxrs/osgi/HttpServiceTrackerCust.java: @Override`

- `src/main/java/hu/blackbelt/jaxrs/osgi/HttpServiceTrackerCust.java: public void modifiedService(ServiceReference<HttpService> reference, HttpService service)`

- `src/main/java/hu/blackbelt/jaxrs/osgi/HttpServiceTrackerCust.java: @Override`

- `src/main/java/hu/blackbelt/jaxrs/osgi/HttpServiceTrackerCust.java: public HttpService addingService(ServiceReference<HttpService> reference)`

- `src/main/java/hu/blackbelt/jaxrs/osgi/ServletExporter.java: @Override`

- `src/main/java/hu/blackbelt/jaxrs/osgi/ServletExporter.java: public void updated(Dictionary properties) throws ConfigurationException`

- `src/test/java/hu/blackbelt/jaxrs/CxfServerManagerTest.java: public class CxfServerManagerTest`

- `src/test/java/hu/blackbelt/jaxrs/CxfServerManagerTest.java: public void setUp() throws Exception`

- `src/test/java/hu/blackbelt/jaxrs/CxfServerManagerTest.java: @Override`

- `src/test/java/hu/blackbelt/jaxrs/CxfServerManagerTest.java: public Bus getBus()`

- `src/test/java/hu/blackbelt/jaxrs/CxfServerManagerTest.java: public void tearDown()`

- `src/test/java/hu/blackbelt/jaxrs/CxfServerManagerTest.java: public void usesBundleThatRegisteredTheApplication()`

- `src/test/java/hu/blackbelt/jaxrs/CxfServerManagerTest.java: public void usesBundleOfApplicationClassWhenServiceIsAlreadyUnregistered()`

- `src/test/java/hu/blackbelt/jaxrs/CxfServerManagerTest.java: public void keepsBundleOnRestart()`

- `src/test/java/hu/blackbelt/jaxrs/CxfServerManagerTest.java: @Override`

- `src/test/java/hu/blackbelt/jaxrs/CxfServerManagerTest.java: @Override`

- `src/test/java/hu/blackbelt/jaxrs/CxfServerManagerTest.java: public Map<String, Object> getProperties()`

- `src/test/java/hu/blackbelt/jaxrs/CxfServerManagerTest.java: public String get()`

- `src/test/java/hu/blackbelt/jaxrs/CxfServerManagerTest.java: @Override`

- `src/test/java/hu/blackbelt/jaxrs/CxfServerManagerTest.java: public Bundle getBundle()`

- `src/test/java/hu/blackbelt/jaxrs/CxfServerManagerTest.java: @Override`


**Files changed:** 27

- `AGENTS.md`

- `CHANGELOG.md`

- `README.md`

- `examples/echo/Echo.java`

- `llms.txt`

- `.../changes/karaf45-jakarta-runtime/.openspec.yaml`

- `openspec/changes/karaf45-jakarta-runtime/design.md`

- `.../changes/karaf45-jakarta-runtime/proposal.md`

- `.../specs/application-management/spec.md`

- `.../specs/cxf-server/spec.md`

- `.../specs/providers/spec.md`

- `openspec/changes/karaf45-jakarta-runtime/tasks.md`

- `pom.xml`

- `.../hu/blackbelt/jaxrs/ApplicationManager.java`

- `.../java/hu/blackbelt/jaxrs/ApplicationStore.java`

- `.../java/hu/blackbelt/jaxrs/CxfServerManager.java`

- `.../java/hu/blackbelt/jaxrs/ServerManager.java`

- `.../hu/blackbelt/jaxrs/SharedProviderStore.java`

- `.../jaxrs/application/BasicApplication.java`

- `.../jaxrs/osgi/BundleDelegatingClassLoader.java`


### karaf-features


**Files changed:** 20

- `AGENTS.md`

- `karaf-features-apache-arrow/pom.xml`

- `.../src/main/feature/feature.xml`

- `karaf-features-common/pom.xml`

- `karaf-features-common/src/main/feature/feature.xml`

- `karaf-features-eclipse-emf/pom.xml`

- `karaf-features-google/pom.xml`

- `karaf-features-google/src/main/feature/feature.xml`

- `karaf-features-jackson/pom.xml`

- `.../src/main/feature/feature.xml`

- `karaf-features-jasperreports/pom.xml`

- `karaf-features-jxls/pom.xml`

- `.../src/main/feature/feature.xml`

- `karaf-features-xdocreport/pom.xml`

- `.../src/main/feature/feature.xml`

- `.../changes/karaf45-jakarta-runtime/.openspec.yaml`

- `openspec/changes/karaf45-jakarta-runtime/design.md`

- `.../changes/karaf45-jakarta-runtime/proposal.md`

- `openspec/changes/karaf45-jakarta-runtime/tasks.md`

- `pom.xml`


### mapper


**Files changed:** 10

- `AGENTS.md`

- `README.md`

- `.../blackbelt/mapper/itest/CoercerServiceTest.java`

- `.../changes/karaf45-jakarta-runtime/.openspec.yaml`

- `openspec/changes/karaf45-jakarta-runtime/design.md`

- `.../changes/karaf45-jakarta-runtime/proposal.md`

- `.../karaf45-jakarta-runtime/specs/features/spec.md`

- `.../specs/mapper-itest/spec.md`

- `openspec/changes/karaf45-jakarta-runtime/tasks.md`

- `pom.xml`


### openapi-generator-cxf-jaxrs-client-osgi-ds

**API Surface:**

- `src/test/java/hu/blackbelt/openapi/JakartaOutputTest.java: public class JakartaOutputTest`

- `src/test/java/hu/blackbelt/openapi/JakartaOutputTest.java: public static final TemporaryFolder OUTPUT = new TemporaryFolder()`

- `src/test/java/hu/blackbelt/openapi/JakartaOutputTest.java: public static void generate()`

- `src/test/java/hu/blackbelt/openapi/JakartaOutputTest.java: public void generatedFilesDoNotUseOldApis()`

- `src/test/java/hu/blackbelt/openapi/JakartaOutputTest.java: public void generatedCodeUsesJakarta()`

- `src/test/java/hu/blackbelt/openapi/JakartaOutputTest.java: public void generatedPomTargetsCxf4()`


**Files changed:** 17

- `AGENTS.md`

- `README.md`

- `llms.txt`

- `.../changes/karaf45-jakarta-runtime/.openspec.yaml`

- `openspec/changes/karaf45-jakarta-runtime/design.md`

- `.../changes/karaf45-jakarta-runtime/proposal.md`

- `.../karaf45-jakarta-runtime/specs/codegen/spec.md`

- `openspec/changes/karaf45-jakarta-runtime/tasks.md`

- `pom.xml`

- `.../codegen/JavaCXFClientOsgiDsCodegen.java`

- `.../resources/JavaJaxRS/cxf/osgi/ds/api.mustache`

- `.../JavaJaxRS/cxf/osgi/ds/api_test.mustache`

- `.../resources/JavaJaxRS/cxf/osgi/ds/model.mustache`

- `.../cxf/osgi/ds/modelServiceActivator.mustache`

- `.../resources/JavaJaxRS/cxf/osgi/ds/pojo.mustache`

- `.../resources/JavaJaxRS/cxf/osgi/ds/pom.mustache`

- `.../hu/blackbelt/openapi/JakartaOutputTest.java`


### osgi-asciidoc-converter


**Files changed:** 8

- `AGENTS.md`

- `llms.txt`

- `.../changes/karaf45-jakarta-runtime/.openspec.yaml`

- `openspec/changes/karaf45-jakarta-runtime/design.md`

- `.../changes/karaf45-jakarta-runtime/proposal.md`

- `.../karaf45-jakarta-runtime/specs/itest/spec.md`

- `openspec/changes/karaf45-jakarta-runtime/tasks.md`

- `pom.xml`


### osgi-configuration-mapper

**API Surface:**

- `src/test/java/hu/blackbelt/configuration/mapper/DefaultTemplatedConfigSetTest.java: public void init() throws IOException, InvalidSyntaxException, InterruptedException`


**Files changed:** 12

- `AGENTS.md`

- `CONTRIBUTING.md`

- `README.md`

- `.../changes/karaf45-jakarta-runtime/.openspec.yaml`

- `openspec/changes/karaf45-jakarta-runtime/design.md`

- `.../changes/karaf45-jakarta-runtime/proposal.md`

- `.../specs/configuration-mapper/spec.md`

- `openspec/changes/karaf45-jakarta-runtime/tasks.md`

- `pom.xml`

- `src/main/bindings/SkipElementProperties.xjc`

- `.../OsgiTemplatedConfigurationSetHandler.java`

- `.../mapper/DefaultTemplatedConfigSetTest.java`


### java-embedded-compiler


**Files changed:** 22

- `AGENTS.md`

- `CONTRIBUTING.md`

- `README.md`

- `java-embedded-compiler-ecj/pom.xml`

- `.../compiler/ecj/EclipseCompilerUtilTest.java`

- `.../rest/northwind/services/CategoryInfo.java`

- `.../rest/northwind/services/CategoryInfo.java`

- `.../src/test/resources/jakarta.ws.rs-api-4.0.0.jar`

- `.../src/test/resources/javax.ws.rs-api-2.1.1.jar`

- `java-embedded-compiler-jdt/pom.xml`

- `.../api/filemanager/JdtCompilerUtilTest.java`

- `.../rest/northwind/services/CategoryInfo.java`

- `.../rest/northwind/services/CategoryInfo.java`

- `.../src/test/resources/jakarta.ws.rs-api-4.0.0.jar`

- `.../src/test/resources/javax.ws.rs-api-2.1.1.jar`

- `llms.txt`

- `.../changes/karaf45-jakarta-runtime/.openspec.yaml`

- `openspec/changes/karaf45-jakarta-runtime/design.md`

- `.../changes/karaf45-jakarta-runtime/proposal.md`

- `.../specs/integration-tests/spec.md`


### osgi-email


**Files changed:** 14

- `AGENTS.md`

- `README.md`

- `llms.txt`

- `.../changes/karaf45-jakarta-runtime/.openspec.yaml`

- `openspec/changes/karaf45-jakarta-runtime/design.md`

- `.../changes/karaf45-jakarta-runtime/proposal.md`

- `.../specs/integration-tests/spec.md`

- `.../specs/karaf-features/spec.md`

- `openspec/changes/karaf45-jakarta-runtime/tasks.md`

- `osgi-email-itest/pom.xml`

- `.../src/test/resources/test-features.xml`

- `osgi-email-karaf-features/pom.xml`

- `.../src/main/feature/feature.xml`

- `pom.xml`


### judo-meta-jql


**Files changed:** 8

- `AGENTS.md`

- `.../changes/karaf45-jakarta-runtime/.openspec.yaml`

- `openspec/changes/karaf45-jakarta-runtime/design.md`

- `.../changes/karaf45-jakarta-runtime/proposal.md`

- `.../specs/osgi-itest/spec.md`

- `openspec/changes/karaf45-jakarta-runtime/tasks.md`

- `osgi-itest/src/test/resources/test-features.xml`

- `pom.xml`


### judo-meta-jsl


**Files changed:** 7

- `AGENTS.md`

- `.../changes/karaf45-jakarta-runtime/.openspec.yaml`

- `openspec/changes/karaf45-jakarta-runtime/design.md`

- `.../changes/karaf45-jakarta-runtime/proposal.md`

- `openspec/changes/karaf45-jakarta-runtime/tasks.md`

- `osgi-itest/src/test/resources/test-features.xml`

- `pom.xml`


### judo-zeta


**Files changed:** 12

- `AGENTS.md`

- `README.md`

- `docs/validation/architecture/overview.md`

- `docs/validation/reference/troubleshooting.md`

- `.../changes/karaf45-jakarta-runtime/.openspec.yaml`

- `openspec/changes/karaf45-jakarta-runtime/design.md`

- `.../changes/karaf45-jakarta-runtime/proposal.md`

- `openspec/changes/karaf45-jakarta-runtime/tasks.md`

- `.../java/hu/blackbelt/judo/zeta/itest/AGENTS.md`

- `osgi-itest/src/test/resources/AGENTS.md`

- `osgi-itest/src/test/resources/test-features.xml`

- `pom.xml`


### osgi-filestore

**API Surface:**

- `filestore-servlet/src/main/java/hu/blackbelt/osgi/filestore/servlet/JakartaUploadContext.java: @Override`

- `filestore-servlet/src/main/java/hu/blackbelt/osgi/filestore/servlet/JakartaUploadContext.java: public String getCharacterEncoding()`

- `filestore-servlet/src/main/java/hu/blackbelt/osgi/filestore/servlet/JakartaUploadContext.java: @Override`

- `filestore-servlet/src/main/java/hu/blackbelt/osgi/filestore/servlet/JakartaUploadContext.java: public String getContentType()`

- `filestore-servlet/src/main/java/hu/blackbelt/osgi/filestore/servlet/JakartaUploadContext.java: @Override`

- `filestore-servlet/src/main/java/hu/blackbelt/osgi/filestore/servlet/JakartaUploadContext.java: public int getContentLength()`

- `filestore-servlet/src/main/java/hu/blackbelt/osgi/filestore/servlet/JakartaUploadContext.java: @Override`

- `filestore-servlet/src/main/java/hu/blackbelt/osgi/filestore/servlet/JakartaUploadContext.java: public long contentLength()`

- `filestore-servlet/src/main/java/hu/blackbelt/osgi/filestore/servlet/JakartaUploadContext.java: @Override`

- `filestore-servlet/src/main/java/hu/blackbelt/osgi/filestore/servlet/JakartaUploadContext.java: public InputStream getInputStream() throws IOException`

- `filestore-servlet/src/test/java/hu/blackbelt/osgi/filestore/servlet/MultipartLimitsTest.java: @Override`

- `filestore-servlet/src/test/java/hu/blackbelt/osgi/filestore/servlet/MultipartLimitsTest.java: public boolean isFinished()`

- `filestore-servlet/src/test/java/hu/blackbelt/osgi/filestore/servlet/MultipartLimitsTest.java: @Override`

- `filestore-servlet/src/test/java/hu/blackbelt/osgi/filestore/servlet/MultipartLimitsTest.java: public boolean isReady()`

- `filestore-servlet/src/test/java/hu/blackbelt/osgi/filestore/servlet/MultipartLimitsTest.java: @Override`

- `filestore-servlet/src/test/java/hu/blackbelt/osgi/filestore/servlet/MultipartLimitsTest.java: public void setReadListener(final ReadListener listener)`


**Files changed:** 25

- `AGENTS.md`

- `filestore-itest/pom.xml`

- `.../osgi/filestore/itest/FilestoreTest.java`

- `filestore-servlet/pom.xml`

- `.../hu/blackbelt/osgi/filestore/servlet/AGENTS.md`

- `.../filestore/servlet/AbstractUploadListener.java`

- `.../osgi/filestore/servlet/DownloadServlet.java`

- `.../filestore/servlet/JakartaUploadContext.java`

- `.../osgi/filestore/servlet/UploadAction.java`

- `.../osgi/filestore/servlet/UploadListener.java`

- `.../osgi/filestore/servlet/UploadServlet.java`

- `.../osgi/filestore/servlet/UploadUtils.java`

- `.../filestore/servlet/utils/CorsProcessor.java`

- `.../osgi/filestore/servlet/BlankTokenTest.java`

- `.../filestore/servlet/MultipartLimitsTest.java`

- `.../servlet/ServletConfigurationWarningTest.java`

- `.../osgi/filestore/servlet/WithoutOsgiTest.java`

- `.../filestore/servlet/utils/CorsProcessorTest.java`

- `llms.txt`

- `.../changes/karaf45-jakarta-runtime/.openspec.yaml`


### judo-meta-asm


**Files changed:** 10

- `.github/CIFLOW.md`

- `AGENTS.md`

- `.../changes/karaf45-jakarta-runtime/.openspec.yaml`

- `openspec/changes/karaf45-jakarta-runtime/design.md`

- `.../changes/karaf45-jakarta-runtime/proposal.md`

- `openspec/changes/karaf45-jakarta-runtime/tasks.md`

- `openspec/project.md`

- `osgi-itest/src/test/resources/AGENTS.md`

- `osgi-itest/src/test/resources/test-features.xml`

- `pom.xml`


### judo-meta-esm


**Files changed:** 10

- `AGENTS.md`

- `.../changes/karaf45-jakarta-runtime/.openspec.yaml`

- `openspec/changes/karaf45-jakarta-runtime/design.md`

- `.../changes/karaf45-jakarta-runtime/proposal.md`

- `.../specs/esm-osgi-runtime/spec.md`

- `openspec/changes/karaf45-jakarta-runtime/tasks.md`

- `openspec/project.md`

- `osgi-itest/src/test/resources/AGENTS.md`

- `osgi-itest/src/test/resources/test-features.xml`

- `pom.xml`


### judo-meta-jcl


**Files changed:** 8

- `AGENTS.md`

- `.../changes/karaf45-jakarta-runtime/.openspec.yaml`

- `openspec/changes/karaf45-jakarta-runtime/design.md`

- `.../changes/karaf45-jakarta-runtime/proposal.md`

- `.../specs/osgi-itest/spec.md`

- `openspec/changes/karaf45-jakarta-runtime/tasks.md`

- `osgi-itest/src/test/resources/test-features.xml`

- `pom.xml`


### judo-meta-keycloak


**Files changed:** 11

- `AGENTS.md`

- `README.md`

- `llms.txt`

- `.../changes/karaf45-jakarta-runtime/.openspec.yaml`

- `openspec/changes/karaf45-jakarta-runtime/design.md`

- `.../changes/karaf45-jakarta-runtime/proposal.md`

- `openspec/changes/karaf45-jakarta-runtime/tasks.md`

- `openspec/project.md`

- `osgi-itest/src/test/resources/AGENTS.md`

- `osgi-itest/src/test/resources/test-features.xml`

- `pom.xml`


### judo-meta-liquibase


**Files changed:** 9

- `AGENTS.md`

- `.../changes/karaf45-jakarta-runtime/.openspec.yaml`

- `openspec/changes/karaf45-jakarta-runtime/design.md`

- `.../changes/karaf45-jakarta-runtime/proposal.md`

- `openspec/changes/karaf45-jakarta-runtime/tasks.md`

- `openspec/project.md`

- `osgi-itest/pom.xml`

- `osgi-itest/src/test/resources/test-features.xml`

- `pom.xml`


### judo-meta-measure


**Files changed:** 12

- `AGENTS.md`

- `model-test/src/test/resources/AGENTS.md`

- `model-test/src/test/resources/test-features.xml`

- `.../changes/karaf45-jakarta-runtime/.openspec.yaml`

- `openspec/changes/karaf45-jakarta-runtime/design.md`

- `.../changes/karaf45-jakarta-runtime/proposal.md`

- `.../specs/measure-osgi/spec.md`

- `openspec/changes/karaf45-jakarta-runtime/tasks.md`

- `openspec/project.md`

- `osgi-itest/pom.xml`

- `osgi-itest/src/test/resources/test-features.xml`

- `pom.xml`


### judo-meta-psm


**Files changed:** 8

- `.../changes/karaf45-jakarta-runtime/.openspec.yaml`

- `openspec/changes/karaf45-jakarta-runtime/design.md`

- `.../changes/karaf45-jakarta-runtime/proposal.md`

- `openspec/changes/karaf45-jakarta-runtime/tasks.md`

- `osgi-itest/pom.xml`

- `osgi-itest/src/test/resources/AGENTS.md`

- `osgi-itest/src/test/resources/test-features.xml`

- `pom.xml`


### judo-meta-query


**Files changed:** 11

- `AGENTS.md`

- `CONTRIBUTING.md`

- `.../changes/karaf45-jakarta-runtime/.openspec.yaml`

- `openspec/changes/karaf45-jakarta-runtime/design.md`

- `.../changes/karaf45-jakarta-runtime/proposal.md`

- `.../specs/osgi-bundle/spec.md`

- `openspec/changes/karaf45-jakarta-runtime/tasks.md`

- `openspec/project.md`

- `osgi-itest/src/test/resources/AGENTS.md`

- `osgi-itest/src/test/resources/test-features.xml`

- `pom.xml`


### judo-meta-rdbms


**Files changed:** 8

- `AGENTS.md`

- `.../changes/karaf45-jakarta-runtime/.openspec.yaml`

- `openspec/changes/karaf45-jakarta-runtime/design.md`

- `.../changes/karaf45-jakarta-runtime/proposal.md`

- `openspec/changes/karaf45-jakarta-runtime/tasks.md`

- `openspec/project.md`

- `osgi-itest/src/test/resources/test-features.xml`

- `pom.xml`


### judo-meta-ui


**Files changed:** 11

- `AGENTS.md`

- `README.md`

- `llms.txt`

- `.../changes/karaf45-jakarta-runtime/.openspec.yaml`

- `openspec/changes/karaf45-jakarta-runtime/design.md`

- `.../changes/karaf45-jakarta-runtime/proposal.md`

- `.../specs/osgi-itest/spec.md`

- `.../specs/runtime/osgi-and-cli/spec.md`

- `openspec/changes/karaf45-jakarta-runtime/tasks.md`

- `osgi-itest/src/test/resources/test-features.xml`

- `pom.xml`


### judo-meta-expression

**API Surface:**

- `osgi-itest/src/test/java/hu/blackbelt/judo/meta/expression/osgi/itest/KarafFeatureProvider.java: public static final String KARAF_VERSION = "4.5.1"`


**Files changed:** 10

- `AGENTS.md`

- `.../changes/karaf45-jakarta-runtime/.openspec.yaml`

- `openspec/changes/karaf45-jakarta-runtime/design.md`

- `.../changes/karaf45-jakarta-runtime/proposal.md`

- `.../karaf45-jakarta-runtime/specs/osgi/spec.md`

- `openspec/changes/karaf45-jakarta-runtime/tasks.md`

- `.../osgi/itest/KarafFeatureProvider.java`

- `osgi-itest/src/test/resources/AGENTS.md`

- `osgi-itest/src/test/resources/test-features.xml`

- `pom.xml`


### judo-meta-expression-asm

**API Surface:**

- `osgi-itest/src/test/java/hu/blackbelt/judo/meta/expression/asm/osgi/itest/KarafFeatureProvider.java: public static final String KARAF_VERSION = "4.5.1"`


**Files changed:** 9

- `AGENTS.md`

- `.../changes/karaf45-jakarta-runtime/.openspec.yaml`

- `openspec/changes/karaf45-jakarta-runtime/design.md`

- `.../changes/karaf45-jakarta-runtime/proposal.md`

- `openspec/changes/karaf45-jakarta-runtime/tasks.md`

- `.../asm/osgi/itest/KarafFeatureProvider.java`

- `osgi-itest/src/test/resources/AGENTS.md`

- `osgi-itest/src/test/resources/test-features.xml`

- `pom.xml`


### judo-meta-expression-esm

**API Surface:**

- `osgi-itest/src/test/java/hu/blackbelt/judo/meta/expression/esm/osgi/itest/KarafFeatureProvider.java: public static final String KARAF_VERSION = "4.5.1"`


**Files changed:** 10

- `AGENTS.md`

- `.../changes/karaf45-jakarta-runtime/.openspec.yaml`

- `openspec/changes/karaf45-jakarta-runtime/design.md`

- `.../changes/karaf45-jakarta-runtime/proposal.md`

- `.../specs/osgi-itest/spec.md`

- `openspec/changes/karaf45-jakarta-runtime/tasks.md`

- `openspec/project.md`

- `.../esm/osgi/itest/KarafFeatureProvider.java`

- `osgi-itest/src/test/resources/test-features.xml`

- `pom.xml`


### judo-meta-expression-psm

**API Surface:**

- `osgi-itest/src/test/java/hu/blackbelt/judo/meta/expression/psm/osgi/itest/KarafFeatureProvider.java: public static final String KARAF_VERSION = "4.5.1"`


**Files changed:** 12

- `AGENTS.md`

- `README.md`

- `llms.txt`

- `.../changes/karaf45-jakarta-runtime/.openspec.yaml`

- `openspec/changes/karaf45-jakarta-runtime/design.md`

- `.../changes/karaf45-jakarta-runtime/proposal.md`

- `.../specs/osgi-itest/spec.md`

- `openspec/changes/karaf45-jakarta-runtime/tasks.md`

- `openspec/project.md`

- `.../psm/osgi/itest/KarafFeatureProvider.java`

- `osgi-itest/src/test/resources/test-features.xml`

- `pom.xml`


### judo-psm-generator-jaxrs


**Files changed:** 19

- `AGENTS.md`

- `README.md`

- `.../main/resources/rest/api/rest.service.java.hbs`

- `.../rest/api/rest.service.operation.fragment.hbs`

- `.../rest/guice/guice-rest-provider.java.hbs`

- `.../rest/impl/application.config.impl.java.hbs`

- `.../resources/rest/impl/rest.service.impl.java.hbs`

- `.../main/resources/rest/impl/rest.utils.java.hbs`

- `.../rest/osgi/application.config.osgi.java.hbs`

- `judo-psm-generator-jaxrs-test/pom.xml`

- `.../generator/psm/jaxrs/test/CacheControlTest.java`

- `.../changes/karaf45-jakarta-runtime/.openspec.yaml`

- `openspec/changes/karaf45-jakarta-runtime/design.md`

- `.../changes/karaf45-jakarta-runtime/proposal.md`

- `.../karaf45-jakarta-runtime/specs/api/spec.md`

- `.../karaf45-jakarta-runtime/specs/guice/spec.md`

- `.../karaf45-jakarta-runtime/specs/osgi/spec.md`

- `openspec/changes/karaf45-jakarta-runtime/tasks.md`

- `pom.xml`


### judo-meta-script

**API Surface:**

- `osgi-itest/src/test/java/hu/blackbelt/judo/meta/script/osgi/itest/KarafFeatureProvider.java: public static final String KARAF_VERSION = "4.5.1"`


**Files changed:** 10

- `AGENTS.md`

- `README.md`

- `.../changes/karaf45-jakarta-runtime/.openspec.yaml`

- `openspec/changes/karaf45-jakarta-runtime/design.md`

- `.../changes/karaf45-jakarta-runtime/proposal.md`

- `.../specs/osgi-itest/spec.md`

- `openspec/changes/karaf45-jakarta-runtime/tasks.md`

- `.../script/osgi/itest/KarafFeatureProvider.java`

- `osgi-itest/src/test/resources/test-features.xml`

- `pom.xml`


### judo-rdbms-schema


**Files changed:** 7

- `.../testupdateaction-backend/pom.xml`

- `.../judo/rdbms/schema/test/fixtures/AGENTS.md`

- `.../test/fixtures/RdbmsDatasourceFixture.java`

- `.../changes/karaf45-jakarta-runtime/.openspec.yaml`

- `openspec/changes/karaf45-jakarta-runtime/design.md`

- `.../changes/karaf45-jakarta-runtime/proposal.md`

- `openspec/changes/karaf45-jakarta-runtime/tasks.md`


### judo-tatami-client


**Files changed:** 7

- `AGENTS.md`

- `.../pom.xml`

- `.../changes/karaf45-jakarta-runtime/.openspec.yaml`

- `openspec/changes/karaf45-jakarta-runtime/design.md`

- `.../changes/karaf45-jakarta-runtime/proposal.md`

- `openspec/changes/karaf45-jakarta-runtime/tasks.md`

- `pom.xml`


### judo-runtime-core

**API Surface:**

- `judo-runtime-core-guice-cxf/src/main/java/hu/blackbelt/judo/runtime/core/jaxrs/cxf/server/guice/providers/JacksonJaxbJsonProviderProvider.java: public class JacksonJaxbJsonProviderProvider implements Provider<JacksonXmlBindJsonProvider>`

- `judo-runtime-core-guice-cxf/src/main/java/hu/blackbelt/judo/runtime/core/jaxrs/cxf/server/guice/providers/JacksonJaxbJsonProviderProvider.java: public JacksonXmlBindJsonProvider get()`


**Files changed:** 59

- `AGENTS.md`

- `README.md`

- `judo-runtime-core-dao-rdbms-liquibase/pom.xml`

- `judo-runtime-core-guice-cxf/agent-docs/README.md`

- `judo-runtime-core-guice-cxf/pom.xml`

- `.../jaxrs/cxf/server/guice/providers/AGENTS.md`

- `.../guice/providers/CxfJaxrsServerProvider.java`

- `.../providers/JacksonJaxbJsonProviderProvider.java`

- `.../judo/runtime/core/guice/CalcApplication.java`

- `.../judo/runtime/core/guice/CalcModule.java`

- `.../judo/runtime/core/guice/CalcService.java`

- `.../core/guice/JudoCxfModuleProvidersTest.java`

- `judo-runtime-core-guice-filestore/pom.xml`

- `.../judo/runtime/core/filestore/guice/AGENTS.md`

- `.../core/filestore/guice/FileStoreServlets.java`

- `judo-runtime-core-guice-jetty/pom.xml`

- `.../runtime/core/jetty/guice/JettyContainer.java`

- `.../core/jetty/guice/JettyContainer.java.AGENTS.md`

- `.../jetty/guice/JettyContainerLifecycleTest.java`

- `judo-runtime-core-guice-keycloak/pom.xml`


### judo-tatami


**Files changed:** 13

- `AGENTS.md`

- `judo-tatami-karaf-features/pom.xml`

- `.../src/main/feature/feature.xml`

- `judo-tatami-osgi-itest/AGENTS.md`

- `.../osgi/itest/TransformationModeKarafITest.java`

- `.../src/test/resources/test-features.xml`

- `llms.txt`

- `.../changes/karaf45-jakarta-runtime/.openspec.yaml`

- `openspec/changes/karaf45-jakarta-runtime/design.md`

- `.../changes/karaf45-jakarta-runtime/proposal.md`

- `.../specs/karaf-features/spec.md`

- `openspec/changes/karaf45-jakarta-runtime/tasks.md`

- `pom.xml`


### judo-platform

**API Surface:**

- `judo-platform-itest/src/test/java/hu/blackbelt/runtime/judo/platform/itest/start/PlatformStartKarafTest.java: public class PlatformStartKarafTest`

- `judo-platform-itest/src/test/java/hu/blackbelt/runtime/judo/platform/itest/start/PlatformStartKarafTest.java: public void t01_everyBundleIsResolvedAndStarted() throws Exception`

- `judo-platform-itest/src/test/java/hu/blackbelt/runtime/judo/platform/itest/start/PlatformStartKarafTest.java: public void t02_mandatoryComponentsAreActive() throws Exception`

- `judo-platform-itest/src/test/java/hu/blackbelt/runtime/judo/platform/itest/start/PlatformStartKarafTest.java: public void t03_healthCheckAnswers() throws Exception`

- `judo-platform-services/judo-services-transaction-itest/src/test/java/hu/blackbelt/judo/services/itest/KarafFeatureProvider.java: public static final String KARAF_VERSION = "4.5.1"`


**Files changed:** 57

- `AGENTS.md`

- `README.md`

- `.../blackbelt/judo/platform/configuraton/AGENTS.md`

- `.../PlatformTemplatedConfigSetTest.java`

- `.../src/main/resources/pom-template.xml`

- `.../judo/platform/itest/persistence/AGENTS.md`

- `.../persistence/SchemaCompatibilityKarafTest.java`

- `.../runtime/judo/platform/itest/query/AGENTS.md`

- `.../itest/query/PersistedQueryModelKarafTest.java`

- `.../runtime/judo/platform/itest/start/AGENTS.md`

- `.../itest/start/PlatformStartKarafTest.java`

- `judo-platform-itest/standalone-integration-test.py`

- `judo-platform-itest/standalone/pom.xml`

- `judo-platform-karaf-features/pom.xml`

- `.../src/main/feature/feature-sdk.xml`

- `.../src/main/feature/feature.xml`

- `.../src/main/feature/feature.xml.AGENTS.md`

- `judo-platform-karaf-offline/pom.xml`

- `judo-platform-northwind-esm-rest/pom.xml`

- `judo-platform-northwind-psm-rest/pom.xml`


### judo-jsl-fullstack-karaf-project-template


**Files changed:** 14

- `AGENTS.md`

- `.../AGENTS.md`

- `.../src/main/resources/karaf-features/pom.xml.hbs`

- `.../src/main/resources/karaf-offline/pom.xml.hbs`

- `.../src/main/resources/pom.xml.hbs`

- `.../src/main/resources/rest/pom.xml.hbs`

- `.../AGENTS.md`

- `.../karaf/project/test/JakartaRuntimeTest.java`

- `.../changes/karaf45-jakarta-runtime/.openspec.yaml`

- `openspec/changes/karaf45-jakarta-runtime/design.md`

- `.../changes/karaf45-jakarta-runtime/proposal.md`

- `.../specs/application-templates/spec.md`

- `openspec/changes/karaf45-jakarta-runtime/tasks.md`

- `pom.xml`



## Module: judo-esm-fullstack-project-template

### Module Architecture (from AGENTS.md)


# AI Assistant Guide for JUDO ESM Fullstack Project Template

This file provides comprehensive guidance for AI coding assistants (Claude Code, Cursor, GitHub Copilot, etc.) when working with code in this repository.

## Project Overview


This is the **judo-esm-fullstack-project-template** - a Maven-based code generation archetype that produces complete fullstack JUDO applications. This is NOT a consumer application, but rather the template/generator that creates them.

### What This Repository Does

- Generates complete JUDO fullstack project structures from ESM models
- Uses Handlebars templates (`.hbs` files) to generate Java, TypeScript, configuration, and documentation
- Provides helper classes (`EsmProjectHelper`, `StoredVariableHelper`) for template rendering
- Produces projects with: backend (Karaf/OSGi), frontend (React/TypeScript), database schemas, REST APIs, and documentation

### Key Distinction

**This repository**: Template/archetype for code generation
**Generated projects**: Consumer applications built with JUDO platform

The `AGENTS.md.hbs` file in `judo-esm-fullstack-project-template-root/src/main/resources/` is a template that gets included in **generated projects**, not documentation for this repository. JUDO development guides (formerly `agent-docs/`) live in [judo-blueprint](https://github.com/BlackBeltTechnology/judo-blueprint). Generated projects contain no agent-harness configuration (no `.claude/`, skills, subagents or hooks); JUDO agent behaviour is delivered by a separate pi plugin.

## Code Instructions

1. First think through the problem, read the codebase for relevant files.
2. Before you make any major changes, check in with me and I will verify the plan.
3. Please every step of the way just give me a high level explanation of what changes you made.
4. Make every task and code change you do as simple as possible. We want to avoid making any massive or complex changes. Every change should impact as little code as possible. Everything is about simplicity.
5. Maintain a documentation file that describes how the architecture of the app works inside and out.
6. Never speculate about code you have not opened. If the user references a specific file, you MUST read the file before answering. Make sure to investigate and read relevant files BEFORE answering questions about the codebase. Never make any claims about code before investigating unless you are certain of the correct answer - give grounded and hallucination-free answers.
7. For implementation use TDD (Test-Driven Development): write or update tests first to define the expected behaviour, verify they fail, then write the minimal implementation to make them pass.
8. Use DRY (Don't Repeat Yourself): extract reusable logic into separate classes, utilities, or components. If the same pattern appears in multiple places, refactor it into a shared helper.

## Tech Stack

- **Java 21** - Template helper implementation
- **Maven** - Build system and project structure
- **Handlebars** - Template engine for code generation
- **JUDO Generator Commons** - Template utilities
- **JUDO Meta ESM** - Model metamodel
- **Lombok** - Code generation for Java helpers
- **JUnit/Surefire** - Testing framework

## Project Structure

```
judo-esm-fullstack-project-template/
├── judo-esm-fullstack-project-template-common/
│   └── src/main/java/hu/blackbelt/judo/esm/fullstack/project/archetype/
│       ├── EsmProjectHelper.java          # Template helper methods
│       └── StoredVariableHelper.java      # Variable storage utilities
├── judo-esm-fullstack-project-template-root/
│   └── src/main/resources/
│       ├── fullstack-project.yaml         # Template definitions
│       ├── *.hbs                          # Root-level templates
│       └── [subdirectories]/*.hbs         # Module-specific templates
├── judo-esm-fullstack-project-template-application/
│   └── (Application-specific templates)
├── judo-esm-fullstack-project-template-test/
│   └── (Test infrastructure)
└── pom.xml                                # Root build configuration
```

## Build Commands

### Full Build
```bash
mvn clean install
```

### Run Tests Only
```bash
mvn clean test
```

### Build Without Tests
```bash
mvn clean install -DskipTests
```

### Build Specific Module
```bash
cd judo-esm-fullstack-project-template-common
mvn clean install
```

### Profile-Based Builds
```bash
# Skip module builds
mvn clean install -DskipModules=true

# Sign artifacts (for release)
mvn clean install -Psign-artifacts

# Deploy to specific repository
mvn clean deploy -Prelease-judong
mvn clean deploy -Prelease-central
```

## Development Workflow

### Modifying Template Files

1. Template files are located in `judo-esm-fullstack-project-template-root/src/main/resources/`
2. Use `.hbs` extension for Handlebars templates
3. Template configuration is in `fullstack-project.yaml`
4. Build the project to package templates: `mvn clean install`

### Adding New Templates

1. Create `.hbs` file in appropriate subdirectory under `src/main/resources/`
2. Register template in `fullstack-project.yaml`:
   ```yaml
   - name: my-new-template
     pathExpression: "'path/to/output'"
     templateName: path/to/template.hbs
     actorTypeBased: false
   ```
3. Build project: `mvn clean install`
4. Test with JUDO ESM generator plugin in a consumer project

### Modifying Template Helpers

1. Edit helper classes in `judo-esm-fullstack-project-template-common/src/main/java/`
2. Helper methods must be `public static` to be accessible in templates
3. Use `@TemplateHelper` annotation on helper classes
4. Build common module: `cd judo-esm-fullstack-project-template-common && mvn clean install`
5. Build root module to pick up changes

### Template Helper Usage in .hbs Files

Available helper methods (from `EsmProjectHelper`):
- `{{ plainName string }}` - Convert to lowercase with underscores
- `{{ pathName fqName }}` - Convert FQN to path-safe name
- `{{ filePathName fqName }}` - Convert FQN to file system path
- `{{ packageName name }}` - Extract package name from namespace

### Testing Changes

This project uses Maven test infrastructure:
- Test module: `judo-esm-fullstack-project-template-test/`
- Run tests: `mvn clean test`
- Test reports: `target/surefire-reports/`

To test template changes in a real project:
1. Build this template: `mvn clean install`
2. Use the SNAPSHOT version in a test project's `pom.xml`
3. Run `judo-esm-generator-maven-plugin` with the test project
4. Verify generated output

## Important Constraints

### Template Development Rules

- **Never edit generated projects directly** - Changes must be made in `.hbs` templates here
- **Template syntax**: Use Handlebars syntax (`{{ }}`, `{{# }}`, etc.)
- **Helper methods**: Must be static and annotated with `@TemplateHelper`
- **Version management**: Use `${revision}` property for CI-friendly versioning
- **File permissions**: Set via `permission: rwxrwx---` in `fullstack-project.yaml`

### Build Constraints

- **Java 21 required** - Set in `maven.compiler.source` and `maven.compiler.target`
- **Maven 3.9.4+** - Minimum version specified in properties
- **OSGi/Felix Bundle Plugin** - All modules are OSGi bundles
- **Flatten Maven Plugin** - Resolves CI-friendly versions

### Dependency Management

- Parent POM manages all dependency versions
- JUDO platform versions locked in properties:
  - `judo-generator-commons-version`
  - `judo-meta-esm-version`
  - `judo-tatami-version`
- Update versions in root `pom.xml` properties section

## Maven Profiles

### Available Profiles

- **modules** (active by default) - Builds all modules
- **sign-artifacts** - Signs artifacts with GPG for release
- **release-dummy** - Deploys to local file system for testing
- **release-judong** - Deploys to JUDO Nexus repository
- **release-central** - Deploys to Maven Central via Sonatype
- **generate-github-asciidoc-diagrams** - Generates PNG diagrams from AsciiDoc
- **update-source-code-license** - Updates license headers in source files

### Using Profiles

```bash
# Build with specific profile
mvn clean install -Prelease-dummy

# Multiple profiles
mvn clean install -Psign-artifacts,release-central

# Skip modules profile
mvn clean install -DskipModules=true
```

## Common Tasks

### Update JUDO Platform Versions

1. Edit root `pom.xml` properties:
   ```xml
   <judo-generator-commons-version>NEW_VERSION</judo-generator-commons-version>
   <judo-meta-esm-version>NEW_VERSION</judo-meta-esm-version>
   <judo-tatami-version>NEW_VERSION</judo-tatami-version>
   ```
2. Build: `mvn clean install`
3. Test with sample project

### Update License Headers

```bash
mvn clean process-sources -Pupdate-source-code-license
```

### Generate Code Coverage Report

```bash
mvn clean test
# Reports in target/site/jacoco/
```

### Create Release

1. Ensure clean working directory: `git status`
2. Update version: Edit `<revision>` in root `pom.xml`
3. Build and test: `mvn clean install`
4. Sign and deploy: `mvn clean deploy -Psign-artifacts,release-judong`
5. Tag release: `git tag -a v1.0.0 -m "Release 1.0.0"`
6. Push: `git push && git push --tags`

## Template Variables

Templates have access to model-based variables through the JUDO ESM generator:

### Common Variables in Templates

- `{{ model.name }}` - The ESM model name
- `{{ lowerCase model.name }}` - Lowercase model name
- `{{ upperCase model.name }}` - Uppercase model name
- Template parameters from generator configuration (groupId, artifactId, version, etc.)

### Conditional Logic in Templates

```handlebars
{{#if frontendType}}
  Frontend type is: {{frontendType}}
{{/if}}

{{#each actors}}
  Actor: {{this.name}}
{{/each}}
```

## File Organization

### Template Categories

1. **Root templates** - Core project files (pom.xml, README, judo.sh)
2. **generator-overrides/** - User override mechanisms

### Copy vs Generate

Templates can be:
- **Generated** (`.hbs` processed) - Default behavior
- **Copied** (`copy: true` in yaml) - Static files (e.g., `.gitignore`)

## Git Workflow

- **Main branch**: `develop`
- **Feature branches**: `feature/JNG-XXXX_Description`
- This repository tracks template source, not generated output
- `.gitignore` excludes: `target/`, `.settings/`, `*.iml`, etc.
- **All commits must reference JIRA ticket**: `JNG-XXX` in commit message

## Documentation

### Repository Documentation (this repo)

- `README.md` - User-facing archetype usage guide
- `CONTRIBUTING.md` - Contribution guidelines
- `AGENTS.md` (this file) - AI assistant guidance for template development
- `CLAUDE.md` - Pointer to this file for Claude Code compatibility

### Generated Project Documentation (templates)

- `AGENTS.md.hbs` - Minimal, harness-agnostic AI assistant guide (generated once, then user-owned via `.generator-ignore`)

## Key Dependencies

```xml
<!-- Template Engine -->
<dependency>
  <groupId>com.github.jknack</groupId>
  <artifactId>handlebars</artifactId>
  <version>4.1.2</version>
</dependency>

<!-- JUDO Metamodel -->
<dependency>
  <groupId>hu.blackbelt.judo.meta</groupId>
  <artifactId>hu.blackbelt.judo.meta.esm.model</artifactId>
  <version>${judo-meta-esm-version}</version>
</dependency>

<!-- JUDO Generator Commons -->
<dependency>
  <groupId>hu.blackbelt.judo.generator</groupId>
  <artifactId>judo-generator-commons</artifactId>
  <version>${judo-generator-commons-version}</version>
</dependency>
```

## Troubleshooting

### Build Failures

**"Cannot resolve ${revision}"**
- Run: `mvn clean install` from root (flatten-maven-plugin will resolve)

**"Class not found: EsmProjectHelper"**
- Build common module first: `cd judo-esm-fullstack-project-template-common && mvn clean install`

**"Template not found"**
- Check `fullstack-project.yaml` for correct path
- Verify `.hbs` file exists in `src/main/resources/`

### Testing Generated Projects

1. Build template: `mvn clean install`
2. Note SNAPSHOT version from build output
3. Create test project with `judo-esm-generator-maven-plugin`
4. Point plugin to template: `<version>YOUR-SNAPSHOT</version>`
5. Generate: `mvn generate-sources`
6. Inspect: `target/classes/` for generated files

## Best Practices

1. **Test template changes** - Always generate a test project after modifications
2. **Use helper methods** - Don't duplicate string transformation logic in templates
3. **Document template parameters** - Add comments in `.hbs` files
4. **Follow existing patterns** - Study similar templates before creating new ones
5. **Version control** - Commit template changes with descriptive messages
6. **Build incrementally** - Build and test each module after changes
7. **Review generated output** - Ensure templates produce valid, formatted code

## Additional Resources

- **README.md** - Comprehensive project documentation with usage examples
- **CONTRIBUTING.md** - Detailed contribution guidelines and workflow
- **.github/CIFLOW.md** - CI/CD workflows and release process
- https://github.com/BlackBeltTechnology/judo-meta-esm - ESM metamodel documentation
- https://github.com/BlackBeltTechnology/judo-community - JUDO community hub
- https://internal-documentation.judo.technology - JUDO platform documentation

## commons-lang3 (JNG-6430)

Helpers use `org.apache.commons.lang3.StringUtils` (`capitalize`/`uncapitalize`); root `pom.xml` shared `<dependencies>` adds `commons-lang3:3.14.0` next to `handlebars`. Was handlebars' shaded `com.github.jknack.handlebars.internal.lang3`, absent in handlebars 4.4.0 → `NoClassDefFoundError` when a newer handlebars wins on the generator classpath.

## Build tool versions (JNG-6500)

Lombok 1.18.48, JaCoCo 0.8.16, explicit `<proc>full</proc>` on `maven-compiler-plugin` (root `pom.xml` and generated root + application poms, ecj and javac branch). Generated poms: Lombok 1.18.48, Mockito 5.25.0 (`mockito-core` + `mockito-junit-jupiter`). JDK stays 21. Change of a version in a `pom.xml.hbs` needs the same change in `src/test/resources/baseline-*`.


## Design

## Context

The largest and riskiest step of the Java 25 work. It is done on Java 21, so that it can be released and used on its own.

## Goals / Non-Goals

**Goals:** the same application behaviour on Karaf 4.5, proven by the same tests.
**Non-Goals:** supporting `javax` and `jakarta` applications in one container.

## Decisions

**D1 One coordinated branch.** All modules move on one feature branch in rank order. Merging half of it would leave `develop` without a working platform. Pull requests merge upstream first, in one session.

**D2 Mechanical conversion first.** One commit per module contains only the scripted package change. Manual fixes follow in separate commits, so that reviewers can skip the first one. The script is `convert-jakarta.py`. Run on all 39 modules on 2026-12-30 it left two places for a manual change, and a second run changed nothing. It also removes the CXF features from `test-features.xml`: the tests of the model modules install them without need, and do not start on Karaf 4.5 with them.

**D3 Convert three APIs only.** `javax.ws.rs`, `javax.servlet` and `javax.xml.bind` become `jakarta`. The trial ran with everything else on `javax`: `annotation`, `inject`, `mail`, `json`, `validation`, `transaction`. OSGi `Import-Package` ranges, SCR descriptors, `feature.xml` files, templates (`*.hbs`) and string literals are converted too.

**D4 Old JAXB for libraries.** A library that needs `javax.xml.bind` gets it from the ServiceMix bundles, as in the trial. docx4j is the known open case (finding F13).

**D5 No maintenance of the old line.** Decided by Robert Csakany on 2026-12-30: no support for the old Karaf, so there are no maintenance branches. Published `javax` releases stay available, but get no fixes. Because of that, `develop` must stay releasable until all pull requests are ready: they are merged together, and the last release before the merge is named in the migration guide. The 16 modules whose published result changes get the next major version. The 20 script-only modules, `judo-meta-jsl`, `java-embedded-compiler` and `judo-tatami-client` change only their tests and keep their version, because a new major version of a model would force everything that uses it to be rebuilt.

**D6 JNG-6488 step 3 comes first.** Guice 6 and Guava 33 change the same Karaf features. JNG-6488 is done.

**D7 One variant.** Only the Jakarta variant is published, no `javax` twin per release. `guice-cxf` and `guice-jetty` move to CXF 4 and Jetty 12 together with the rest, coordinated with `standalone-guice-runtime`, which is developed at the same time.

**D9 What the script alone is enough for.** Tried on JDK 21 with the published versions of the other modules: 20 modules build and pass their tests after the script. In 17 of them the log confirms Karaf 4.5.1. `judo-meta-query` and `mapper` pass, but keep no Karaf log. `judo-rdbms-schema` has no test in Karaf. `osgi-email`, `judo-tatami` and `judo-meta-jsl` need more, see their module tasks.

**D10 CXF features belong to `karaf-features`.** All other feature files for third-party libraries are there. The repository is `mvn:hu.blackbelt.karaf.features/apache-cxf-features/${karaf-features-version}/xml/features`; it replaces `mvn:org.apache.cxf.karaf/apache-cxf/...` and needs `jackson-features` next to it. The feature names stay the same, but only the ones JUDO uses exist.

**D11 Branch versions.** The local build uses the snapshots of the other modules, but CI uses the versions in `pom.xml`. After each group of ranks, the `<name>-version` properties of the next modules are set to the versions published from this branch (`..._feature_JNG_6548_Karaf45Jakarta`). Otherwise their CI runs with the old `develop` versions and fails. The release after the merge replaces them.

**D8 Known start problem.** Starts of Northwind sometimes stall, also on Karaf 4.4 (JNG-6526). A stalled start is repeated and counted, not treated as a failure of this change.

## Risks / Trade-offs

- Spring stays on 5.3, which gets no free updates any more. Spring 6 needs Jakarta transactions, but Pax TransX is still `javax`.
- PostgreSQL, the reference projects, frontends and performance were not part of the trial.
- Missing `Import-Package` changes only show at runtime. Integration tests must start every feature, not only compile.
- 39 modules on one branch drift from `develop`. The branch should be short-lived.

## Batch run

JDK 21. Expect stops: this change is not mechanical everywhere.

