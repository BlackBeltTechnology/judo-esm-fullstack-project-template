/*
 * JNG-6395 single-dash `modelName` IT — verification.
 *
 * Companion to dashed-modelname/verify.groovy: same assertions but for
 * a single-dash name (Test-Foo). Catches regressions where multi-dash
 * works but single-dash doesn't (and vice versa).
 */

import java.nio.file.Files
import java.nio.file.Path

def fail(msg) { throw new AssertionError(msg as Object) }

def root = basedir as File
println "[verify] inspecting generated project at: ${root.absolutePath}"

// ---------------------------------------------------------------------
// 1. judo-version.properties contains all six derived forms.
// ---------------------------------------------------------------------
def versionProps = new File(root, "judo-version.properties")
assert versionProps.exists() : "judo-version.properties was not generated"

def props = new Properties()
versionProps.withInputStream { props.load(it) }

[
        modelNamePascal : "TestFoo",
        modelNameCamel  : "testFoo",
        modelNameKebab  : "test-foo",
        modelNameSnake  : "test_foo",
        javaPackageName : "test_foo",
        modelDisplayName: "Test-Foo",
].each { key, expected ->
    def actual = props.getProperty(key)
    if (actual != expected) {
        fail("judo-version.properties: expected ${key}=${expected}, got ${actual}")
    }
}
println "[verify] judo-version.properties contains all six derived forms ✓"

// ---------------------------------------------------------------------
// 2. Root pom.xml uses kebab artifactId and Pascal display name.
// ---------------------------------------------------------------------
def rootPom = new File(root, "pom.xml").text
assert rootPom.contains("<artifactId>test-foo</artifactId>") :
        "root pom.xml: <artifactId> must be kebab-case 'test-foo'; full text:\n${rootPom}"
assert rootPom.contains("<name>TestFoo model</name>") :
        "root pom.xml: <name> must reference PascalCase 'TestFoo model'"
println "[verify] root pom.xml: artifactId=test-foo, name=TestFoo model ✓"

// ---------------------------------------------------------------------
// 3. application/pom.xml uses kebab artifactId.
// ---------------------------------------------------------------------
def appPom = new File(root, "application/pom.xml")
if (appPom.exists()) {
    assert appPom.text.contains("test-foo") :
            "application/pom.xml: must reference kebab 'test-foo'"
    println "[verify] application/pom.xml uses kebab artifactId ✓"
}

// ---------------------------------------------------------------------
// 4. application/sdk/pom.xml uses snake_case in Java/OSGi identifier slots.
// ---------------------------------------------------------------------
def sdkPom = new File(root, "application/sdk/pom.xml")
if (sdkPom.exists()) {
    def sdkText = sdkPom.text
    def dashedIdentifierPatterns = [
            ~/<apiPrefix>[^<]*test-foo[^<]*<\/apiPrefix>/,
            ~/<operationPrefix>[^<]*test-foo[^<]*<\/operationPrefix>/,
            ~/<implPrefix>[^<]*test-foo[^<]*<\/implPrefix>/,
            ~/<osgiPrefix>[^<]*test-foo[^<]*<\/osgiPrefix>/,
            ~/<internalWrapperPrefix>[^<]*test-foo[^<]*<\/internalWrapperPrefix>/,
    ]
    dashedIdentifierPatterns.each { pat ->
        def m = sdkText =~ pat
        if (m.find()) {
            fail("application/sdk/pom.xml: identifier slot contains the dashed form (will break javac): ${m[0]}")
        }
    }
    assert sdkText.contains("test_foo") :
            "application/sdk/pom.xml: expected at least one slot to use snake_case 'test_foo'"
    println "[verify] application/sdk/pom.xml: identifier slots use snake_case, no dashed packages ✓"
}

// ---------------------------------------------------------------------
// 5. The .model XMI file uses PascalCase for its filename and `name` attr.
// ---------------------------------------------------------------------
def modelDir = new File(root, "model")
if (modelDir.exists()) {
    def modelFile = new File(modelDir, "TestFoo.model")
    assert modelFile.exists() :
            "model/TestFoo.model expected (PascalCase filename); found: ${modelDir.list()}"
    assert modelFile.text.contains('name="TestFoo"') :
            "model/TestFoo.model: XMI name attribute must be PascalCase 'TestFoo'"
    println "[verify] model/TestFoo.model: PascalCase filename + XMI name ✓"
}

// ---------------------------------------------------------------------
// 6. No generated .java file has a dashed package declaration.
// ---------------------------------------------------------------------
def offending = []
Files.walk(root.toPath()).filter { Files.isRegularFile(it) }.each { Path p ->
    def name = p.fileName.toString()
    if (name.endsWith(".java") || name.endsWith(".java.hbs")) {
        def txt = new String(Files.readAllBytes(p))
        def m = txt =~ /package\s+[\w.]*-[\w.-]*\s*;/
        if (m.find()) offending << "${p}: ${m[0]}"
    }
}
if (!offending.isEmpty()) {
    fail("Found Java package declarations containing '-' (will break javac):\n" + offending.join("\n"))
}
println "[verify] no Java package declarations contain '-' ✓"

println "[verify] JNG-6395 single-dash modelName IT — PASS"
