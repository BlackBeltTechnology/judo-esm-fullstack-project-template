/*
 * JNG-6395 dashed `modelName` IT — verification.
 *
 * After `create-judo-project -DmodelName=My-Multi-Dash-Model`, assert that
 * every identifier-shaped slot in the rendered project uses the right
 * derived form:
 *
 *   - Maven artifactIds          → kebab-case  (my-multi-dash-model[-…])
 *   - Java packages / OSGi names → snake_case  (my_multi_dash_model)
 *   - .model XMI filename + name → PascalCase  (MyMultiDashModel)
 *   - Maven <name> + display     → preserves raw "My-Multi-Dash-Model"
 *
 * Any failure here means the template repo has reintroduced an
 * `{{ lowerCase model.name }}` / `{{ plainName model.name }}` in an
 * identifier slot — exactly the regression class JNG-6395 fixes.
 */

import java.nio.file.Files
import java.nio.file.Path

def fail(msg) { throw new AssertionError(msg as Object) }

// `basedir` is the invoker's working directory — create-judo-project
// writes the generated project tree directly into it.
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
        modelNamePascal : "MyMultiDashModel",
        modelNameCamel  : "myMultiDashModel",
        modelNameKebab  : "my-multi-dash-model",
        modelNameSnake  : "my_multi_dash_model",
        javaPackageName : "my_multi_dash_model",
        modelDisplayName: "My-Multi-Dash-Model",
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
assert rootPom.contains("<artifactId>my-multi-dash-model</artifactId>") :
        "root pom.xml: <artifactId> must be kebab-case; full text:\n${rootPom}"
assert rootPom.contains("<name>MyMultiDashModel model</name>") :
        "root pom.xml: <name> must reference PascalCase form"
println "[verify] root pom.xml: artifactId=my-multi-dash-model, name=MyMultiDashModel model ✓"

// ---------------------------------------------------------------------
// 3. application/pom.xml uses kebab artifactId.
// ---------------------------------------------------------------------
def appPom = new File(root, "application/pom.xml")
if (appPom.exists()) {
    def appPomText = appPom.text
    assert appPomText.contains("my-multi-dash-model") :
            "application/pom.xml: must reference kebab 'my-multi-dash-model'; text:\n${appPomText}"
    println "[verify] application/pom.xml uses kebab artifactId ✓"
} else {
    println "[verify] application/pom.xml not present — skipping"
}

// ---------------------------------------------------------------------
// 4. application/sdk/pom.xml uses snake_case javaPackageName in identifier
//    slots (apiPrefix, operationPrefix, osgiPrefix, …) — NEVER the dashed
//    form. This is the original JNG-6395 failure surface.
// ---------------------------------------------------------------------
def sdkPom = new File(root, "application/sdk/pom.xml")
if (sdkPom.exists()) {
    def sdkText = sdkPom.text
    def dashedIdentifierPatterns = [
            ~/<apiPrefix>[^<]*my-multi-dash-model[^<]*<\/apiPrefix>/,
            ~/<operationPrefix>[^<]*my-multi-dash-model[^<]*<\/operationPrefix>/,
            ~/<implPrefix>[^<]*my-multi-dash-model[^<]*<\/implPrefix>/,
            ~/<osgiPrefix>[^<]*my-multi-dash-model[^<]*<\/osgiPrefix>/,
            ~/<internalWrapperPrefix>[^<]*my-multi-dash-model[^<]*<\/internalWrapperPrefix>/,
    ]
    dashedIdentifierPatterns.each { pat ->
        def m = sdkText =~ pat
        if (m.find()) {
            fail("application/sdk/pom.xml: identifier slot contains the dashed form (will break javac): ${m[0]}")
        }
    }
    assert sdkText.contains("my_multi_dash_model") :
            "application/sdk/pom.xml: expected at least one slot to use snake_case 'my_multi_dash_model'; text:\n${sdkText}"
    println "[verify] application/sdk/pom.xml: identifier slots use snake_case, no dashed packages ✓"
} else {
    println "[verify] application/sdk/pom.xml not present — skipping"
}

// ---------------------------------------------------------------------
// 5. The .model XMI file uses PascalCase for its filename and `name` attr.
// ---------------------------------------------------------------------
def modelDir = new File(root, "model")
if (modelDir.exists()) {
    def modelFile = new File(modelDir, "MyMultiDashModel.model")
    assert modelFile.exists() :
            "model/MyMultiDashModel.model expected (PascalCase filename); found: ${modelDir.list()}"
    def modelText = modelFile.text
    assert modelText.contains('name="MyMultiDashModel"') :
            "model/MyMultiDashModel.model: XMI name attribute must be PascalCase 'MyMultiDashModel'"
    println "[verify] model/MyMultiDashModel.model: PascalCase filename + XMI name ✓"
}

// ---------------------------------------------------------------------
// 6. Grep ALL generated files for the anti-pattern: a Java `package`
//    declaration that contains a dash (would fail javac).
// ---------------------------------------------------------------------
def offending = []
Files.walk(root.toPath()).filter { Files.isRegularFile(it) }.each { Path p ->
    def name = p.fileName.toString()
    if (name.endsWith(".java") || name.endsWith(".java.hbs")) {
        def txt = new String(Files.readAllBytes(p))
        def m = txt =~ /package\s+[\w.]*-[\w.-]*\s*;/
        if (m.find()) {
            offending << "${p}: ${m[0]}"
        }
    }
}
if (!offending.isEmpty()) {
    fail("Found Java package declarations containing '-' (will break javac):\n" + offending.join("\n"))
}
println "[verify] no Java package declarations contain '-' ✓"

println "[verify] JNG-6395 dashed modelName IT — PASS"
