/*
 * JNG-6395 single-dash `modelName` IT — verification.
 *
 * Mirrors the multi-dash IT (../dashed-modelname/verify.groovy) but pinned
 * to -DmodelName=Test-Foo. Catches regressions where the multi-dash case
 * works but a single dash slips through — and vice versa.
 *
 * Helper-derived forms for "Test-Foo":
 *   kebabName  → test-foo
 *   snakeName  → test_foo
 *   pascalName → TestFoo
 *   raw        → Test-Foo
 */

import java.nio.file.Files
import java.nio.file.Path

def fail(msg) { throw new AssertionError(msg as Object) }

def root = basedir as File
println "[verify] inspecting generated project at: ${root.absolutePath}"

// ---------------------------------------------------------------------
// 1. Root pom.xml uses kebab artifactId and raw display name.
// ---------------------------------------------------------------------
def rootPom = new File(root, "pom.xml").text
assert rootPom.contains("<artifactId>test-foo</artifactId>") :
        "root pom.xml: <artifactId> must be kebab-case 'test-foo'; full text:\n${rootPom}"
assert rootPom.contains("<name>Test-Foo model</name>") :
        "root pom.xml: <name> must reference the raw '-DmodelName' input"
println "[verify] root pom.xml: artifactId=test-foo, name='Test-Foo model' ✓"

// ---------------------------------------------------------------------
// 2. application/pom.xml uses kebab artifactId.
// ---------------------------------------------------------------------
def appPom = new File(root, "application/pom.xml")
if (appPom.exists()) {
    assert appPom.text.contains("test-foo") :
            "application/pom.xml: must reference kebab 'test-foo'"
    println "[verify] application/pom.xml uses kebab artifactId ✓"
}

// ---------------------------------------------------------------------
// 3. application/sdk/pom.xml uses snake_case in Java/OSGi identifier
//    slots. Original JNG-6395 failure surface.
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
// 4. The .model XMI file is named after the raw -DmodelName input.
// ---------------------------------------------------------------------
def modelDir = new File(root, "model")
if (modelDir.exists()) {
    def modelFile = new File(modelDir, "Test-Foo.model")
    assert modelFile.exists() :
            "model/Test-Foo.model expected (raw filename); found: ${modelDir.list()}"
    assert modelFile.text.contains('name="Test-Foo"') :
            "model/Test-Foo.model: XMI name attribute must be the raw '-DmodelName'"
    println "[verify] model/Test-Foo.model: raw filename + XMI name ✓"
}

// ---------------------------------------------------------------------
// 5. No generated .java file has a dashed package declaration.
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
