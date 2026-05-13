/*
 * JNG-6395 dashed `modelName` IT — verification.
 *
 * After `create-judo-project -DmodelName=My-Multi-Dash-Model`, assert that
 * every identifier-shaped slot in the rendered project uses the right
 * derived form (produced by the kebabName/snakeName/pascalName helpers
 * in this repo's EsmProjectHelper):
 *
 *   - Maven artifactIds          → kebab-case  (my-multi-dash-model[-…])
 *   - Java packages / OSGi names → snake_case  (my_multi_dash_model)
 *   - Display strings            → raw         ("My-Multi-Dash-Model")
 *
 * Any failure here means the template repo has reintroduced an
 * `{{ lowerCase model.name }}` / `{{ plainName model.name }}` in an
 * identifier slot — exactly the regression class JNG-6395 fixes.
 *
 * Note: the version-updater plugin (on develop) no longer pre-derives or
 * writes the modelName{Pascal,Camel,Kebab,Snake} properties; that
 * concern lives entirely inside EsmProjectHelper now. This verify.groovy
 * therefore probes only the rendered .hbs output.
 */

import java.nio.file.Files
import java.nio.file.Path

def fail(msg) { throw new AssertionError(msg as Object) }

// `basedir` is the invoker's working directory — create-judo-project
// writes the generated project tree directly into it.
def root = basedir as File
println "[verify] inspecting generated project at: ${root.absolutePath}"

// ---------------------------------------------------------------------
// 1. Root pom.xml uses kebab artifactId and raw display name.
// ---------------------------------------------------------------------
def rootPom = new File(root, "pom.xml").text
assert rootPom.contains("<artifactId>my-multi-dash-model</artifactId>") :
        "root pom.xml: <artifactId> must be kebab-case 'my-multi-dash-model'; full text:\n${rootPom}"
assert rootPom.contains("<name>My-Multi-Dash-Model model</name>") :
        "root pom.xml: <name> must reference the raw '-DmodelName' input (display string)"
println "[verify] root pom.xml: artifactId=my-multi-dash-model, name='My-Multi-Dash-Model model' ✓"

// ---------------------------------------------------------------------
// 2. application/pom.xml uses kebab artifactId.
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
// 3. application/sdk/pom.xml uses snake_case in identifier slots
//    (apiPrefix, operationPrefix, osgiPrefix, …) — NEVER the dashed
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
// 4. The .model XMI file is named after the raw -DmodelName input
//    (the develop plugin passes modelName verbatim to the ESM
//    generator).
// ---------------------------------------------------------------------
def modelDir = new File(root, "model")
if (modelDir.exists()) {
    def modelFile = new File(modelDir, "My-Multi-Dash-Model.model")
    assert modelFile.exists() :
            "model/My-Multi-Dash-Model.model expected (raw filename); found: ${modelDir.list()}"
    def modelText = modelFile.text
    assert modelText.contains('name="My-Multi-Dash-Model"') :
            "model/My-Multi-Dash-Model.model: XMI name attribute must be the raw '-DmodelName'"
    println "[verify] model/My-Multi-Dash-Model.model: raw filename + XMI name ✓"
}

// ---------------------------------------------------------------------
// 5. Grep ALL generated files for the anti-pattern: a Java `package`
//    declaration that contains a dash (would fail javac). This is the
//    most direct regression check for JNG-6395.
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
