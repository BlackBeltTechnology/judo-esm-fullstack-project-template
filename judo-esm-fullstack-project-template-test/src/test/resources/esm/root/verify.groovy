/*
 * Invoker post-build checks of the generated Northwind project, pipeline layout (master change adopt-yaml-pipeline;
 * test-plan TP-20 .. TP-24, TP-39). Copied next to the generated root pom by process-test-resources; not a template.
 * Runs further Maven builds in the cloned project, then builds the usePipeline=false tree (root-workflow)
 * and compares the generated sources of both modes (TP-21, task 7.4).
 */
import java.nio.file.Files

File root = basedir
File application = new File(root, 'application')
File buildLog = new File(root, 'build.log')
String mvnHome = System.getProperty('maven.home')
String mvn = new File(mvnHome, 'bin/mvn').absolutePath
List<String> skips = ['-DskipDocker=true', '-DskipSchemaDocker=true', '-DkarafOfflineZip=false', '-DskipInstallE2E=true']

def fail = { String message -> throw new AssertionError(message) }
String lastUnexpected = null // tail of the last nested build with an unexpected outcome (see run)
def check = { boolean condition, String message ->
    if (!condition) fail(lastUnexpected ? message + '\n' + lastUnexpected : message)
}

/*
 * Nested builds inherit the outer (invoker) build the way the invoker's own build does: the same Maven installation
 * (maven.home), local repository, user/global settings and offline mode (script variables from the test pom). They
 * are not forced offline: the usePipeline=false build needs workflow-only plugins (judo-tatami-workflow,
 * judo-tatami-client-workflow, PSM/UI generator plugins) that the pipeline-mode build never resolved.
 */
/** A script variable from the test pom, written as [value] (see there); null when absent or unresolved. */
def scriptVariable = { String name ->
    if (!binding.hasVariable(name)) return null
    String value = binding.getVariable(name)?.toString()?.trim()
    value = value?.startsWith('[') && value.endsWith(']') ? value[1..-2].trim() : value
    (!value || value == 'null' || value.startsWith('${')) ? null : value
}
List<String> inherited = ['-B', "-Dmaven.repo.local=${localRepositoryPath}".toString()]
String userSettings = scriptVariable('userSettingsFile')
String globalSettings = scriptVariable('globalSettingsFile')
if (userSettings && new File(userSettings).isFile()) inherited += ['-s', userSettings]
if (globalSettings && new File(globalSettings).isFile()) inherited += ['-gs', globalSettings]
if (scriptVariable('outerOffline') == 'true') inherited << '-o'
println "verify: nested builds use ${mvn} ${inherited.join(' ')}"

/** The last lines of a nested build log, for the script log and for failure messages. */
def tail = { File log, int count ->
    List<String> all = log.exists() ? log.readLines() : []
    (["---- last ${Math.min(count, all.size())} of ${all.size()} lines of ${log.absolutePath} ----".toString()]
            + all.takeRight(count) + ["---- end of ${log.name} ----".toString()]).join('\n')
}

/**
 * Runs Maven in dir, output to logName under the project root; returns [exitCode, log]. Keeps and prints the log tail when
 * the outcome is not the expected one (expectSuccess=false for the runs that must fail).
 */
def run = { File dir, String logName, List<String> args, boolean expectSuccess = true ->
    File log = new File(root, logName)
    List<String> command = [mvn] + inherited + args
    ProcessBuilder pb = new ProcessBuilder(command).directory(dir).redirectErrorStream(true).redirectOutput(log)
    int exit = pb.start().waitFor()
    println "verify: ${command.drop(1).join(' ')} (in ${root.toPath().relativize(dir.toPath())}) -> ${exit}, see ${logName}"
    if ((exit == 0) != expectSuccess) {
        // The invoker shows only the failure message on the console (streamLogs=false): any failing check after
        // this run carries the tail (see check), so CI shows the nested build's cause.
        lastUnexpected = tail(log, 150)
        println lastUnexpected
    }
    [exit, log.text]
}
def generatorsRun = { String log -> (log =~ /generator ([a-z0-9_-]+) timing/).collect { it[1] } as Set }

// ---------- TP-20: the default build ran the pipeline; sdk/internal/rest compiled its sources ----------
String main = buildLog.text
check(main.contains(':execute (transform-esm-file) @ northwind-application-model'), 'TP-20: no judo-pipeline-maven-plugin execute in the model module')
check(!main.contains('judo-tatami-workflow-maven-plugin') && !main.contains('judo-tatami-client-workflow-maven-plugin'), 'TP-20: a workflow plugin ran')
Set<String> all = generatorsRun(main)
['psm-sdk', 'psm-internal', 'psm-rest', 'psm-app'].each { check(all.contains(it), "TP-20: generator ${it} did not run") }
check(all.any { it.startsWith('ui-react-') } && all.any { it.startsWith('ui-typescript-rest-') } && all.any { it.startsWith('ui-e2e-') }, "TP-20: UI generators missing: ${all}")
check(!main.contains('Starting Zeta ESM validation'), 'TP-23a: validateModels=false (project default) still validated')
['sdk', 'internal', 'rest'].each { module ->
    File sources = new File(application, "${module}/target/generated-sources")
    File classes = new File(application, "${module}/target/classes")
    check(sources.isDirectory() && classes.isDirectory(), "TP-20: ${module} generated sources / classes missing")
    long compiled = Files.walk(classes.toPath()).filter { it.toString().endsWith('.class') }.count()
    check(compiled > 0, "TP-20: ${module} compiled no generated sources")
}

// ---------- TP-21: generated sources equal the usePipeline=false layout ----------
// First, while the clone still holds the default build's output (the reruns below regenerate files).
File generatedRoot = new File(root, '../../test-classes/esm').canonicalFile
File workflow = new File(root.parentFile, 'northwind-workflow')
workflow.deleteDir()
def copyTree = { File from, File to ->
    Files.walk(from.toPath()).forEach { java.nio.file.Path source ->
        java.nio.file.Path target = to.toPath().resolve(from.toPath().relativize(source).toString())
        if (Files.isDirectory(source)) Files.createDirectories(target)
        else Files.copy(source, target, java.nio.file.StandardCopyOption.COPY_ATTRIBUTES)
    }
}
copyTree(new File(generatedRoot, 'root-workflow'), workflow)
copyTree(new File(root, 'model'), new File(workflow, 'model'))
Files.copy(new File(root, 'judo-version.properties').toPath(), new File(workflow, 'judo-version.properties').toPath())
def (int e21, String l21) = run(workflow, '../northwind-workflow-build.log', ['clean', 'install'] + skips)
check(e21 == 0, 'TP-21: the usePipeline=false Northwind build failed, see northwind-workflow-build.log')

Set<String> excluded = ['node_modules', 'dist', 'target', 'pom.xml', '.flattened-pom.xml', 'tsconfig.tsbuildinfo'] as Set
def files = { File dir ->
    Map<String, File> result = new TreeMap<>()
    if (!dir.exists()) return result
    dir.eachFileRecurse { f ->
        String rel = dir.toPath().relativize(f.toPath()).toString()
        if (f.isFile() && !rel.split('/').any { excluded.contains(it) }) result[rel] = f
    }
    result
}
def lines = { File f -> f.readLines() }
// Recorded differences (task 7.4): the pipeline's in-memory UI model vs the workflow's saved one.
def allowed = { String rel, File p, File w ->
    List<String> pl = lines(p), wl = lines(w)
    if (rel ==~ /src\/services\/data-api\/model\/.*\.ts/) {
        // pipeline adds "export type <Class>Attributes = '';" (+ blank line) for classes without attributes
        return pl.findAll { !(it ==~ /export type \w+Attributes = '';/) } .join('\n').replaceAll(/\n\n\n/, '\n\n') == wl.join('\n')
    }
    if (rel ==~ /src\/pages\/[^\/]+\/DashboardPage\/index\.tsx/) {
        return pl.findAll { it.trim() } == wl.findAll { it.trim() } // one blank line
    }
    if (rel ==~ /src\/utilities\/application\/generate-alternative-applications\.ts|public\/i18n\/application_.*\.json/) {
        return pl.sort(false) == wl.sort(false) // application ordering
    }
    if (rel ==~ /(src\/services\/)?\.generated-files.*/) {
        return true // checksums of the files above; the files themselves are compared
    }
    false
}
List<String> differences = []
List<String> recorded = []
List<String> dirs = ['app/src/main/java', 'sdk/target/generated-sources', 'internal/target/generated-sources', 'rest/target/generated-sources']
new File(application, 'frontend-react').eachDir { if (it.name.startsWith('northwind__')) dirs << "frontend-react/${it.name}".toString() }
new File(application, 'e2e').eachDir { if (it.name.startsWith('northwind__')) dirs << "e2e/${it.name}".toString() }
dirs.each { String d ->
    Map<String, File> p = files(new File(application, d)), w = files(new File(workflow, "application/${d}"))
    (p.keySet() + w.keySet()).each { String rel ->
        if (rel == 'generator-parameter.properties' && d.startsWith('frontend-react/')) return // pipeline-only placeholder
        if (!p.containsKey(rel) || !w.containsKey(rel)) { differences << "${d}/${rel}: only in ${p.containsKey(rel) ? 'pipeline' : 'workflow'}"; return }
        if (p[rel].bytes != w[rel].bytes) {
            if (d.startsWith('frontend-react/') && allowed(rel, p[rel], w[rel])) recorded << "${d}/${rel}".toString()
            else differences << "${d}/${rel}: differs".toString()
        }
    }
}
println "verify: TP-21 recorded differences (task 7.4): ${recorded.size()} files"
check(differences.isEmpty(), "TP-21: generated sources differ between the layouts:\n  " + differences.join('\n  '))

// ---------- TP-39 (master D11): the fixed judo-meta versions reach both model-build plugin realms ----------
// Expected versions: src/test/resources/feature-versions-plugin-realms.properties (artifactId=version, group
// hu.blackbelt.judo.meta); absent after closeout 8.5 together with feature-versions.properties.
String realmVersionsFile = scriptVariable('featureRealmVersions')
if (realmVersionsFile && new File(realmVersionsFile).isFile()) {
    Properties expectedRealm = new Properties()
    new File(realmVersionsFile).withInputStream { expectedRealm.load(it) }
    check(!expectedRealm.isEmpty(), "TP-39: ${realmVersionsFile} is empty")
    /** plugin artifactId -> (artifactId -> version) of hu.blackbelt.judo.meta artifacts in its realm. */
    def realms = { File modelDir, String logName ->
        File output = new File(root, logName.replace('.log', '.txt'))
        output.delete()
        def (int exit, String log) = run(modelDir, logName, ['org.apache.maven.plugins:maven-dependency-plugin:3.8.1:resolve-plugins',
                '-DexcludeArtifactIds=lifecycle-mapping', "-DoutputFile=${output.absolutePath}".toString()])
        check(exit == 0 && output.isFile(), "TP-39: resolve-plugins failed in ${modelDir}")
        Map<String, Map<String, String>> result = [:]
        String plugin = null
        output.eachLine { String line ->
            def p = line =~ /^   [^\s:]+:([^\s:]+):maven-plugin:(\S+)$/
            if (p.matches()) { plugin = p[0][1]; result[plugin] = [:]; return }
            def d = line =~ /^      hu\.blackbelt\.judo\.meta:([^\s:]+):jar:([^\s:]+)(:\S+)?$/
            if (plugin && d.matches()) result[plugin][d[0][1]] = d[0][2]
        }
        result
    }
    [['pipeline', new File(application, 'model'), 'judo-pipeline-maven-plugin'],
     ['usePipeline=false', new File(workflow, 'application/model'), 'judo-tatami-workflow-maven-plugin']].each { mode, File dir, String plugin ->
        Map<String, Map<String, String>> found = realms(dir, "verify-tp39-${mode == 'pipeline' ? 'pipeline' : 'workflow'}.log")
        check(found.containsKey(plugin), "TP-39 (${mode}): no ${plugin} realm in application/model, plugins: ${found.keySet()}")
        expectedRealm.stringPropertyNames().sort().each { String artifact ->
            String actual = found[plugin][artifact]
            check(actual == expectedRealm.getProperty(artifact),
                    "TP-39 (${mode}): ${plugin} realm has ${artifact}:${actual}, expected ${expectedRealm.getProperty(artifact)}")
            println "verify: TP-39 (${mode}) ${plugin} realm: ${artifact}:${actual}"
        }
    }
} else {
    println 'verify: TP-39 skipped: no feature-versions-plugin-realms.properties (after closeout 8.5)'
}
File model = new File(application, 'model')
// The frontend build reformats generated files after their checksum is recorded (both layouts), so the reruns of
// the model module pass -DvalidateChecksum=false unless checksum validation is the subject.

// ---------- TP-24: generator enabled: ${...} expansion (-DskipGeneratePsm) ----------
def (int e24, String l24) = run(model, 'verify-tp24.log', ['install', '-DvalidateChecksum=false', '-DskipGeneratePsm'])
check(e24 == 0, 'TP-24: model build with -DskipGeneratePsm failed')
Set<String> g24 = generatorsRun(l24)
check(!g24.any { it.startsWith('psm-') }, "TP-24: PSM generators ran with -DskipGeneratePsm: ${g24}")
check(g24.any { it.startsWith('ui-react-') } && g24.any { it.startsWith('ui-e2e-') }, "TP-24: UI generators did not run: ${g24}")

// ---------- TP-23a: -DvalidateModels=true reaches the pipeline ----------
def (int e23a, String l23a) = run(model, 'verify-tp23a.log', ['install', '-DvalidateChecksum=false', '-DskipGeneratePsm', '-DvalidateModels=true'])
check(e23a == 0 && l23a.contains('Starting Zeta ESM validation'), 'TP-23a: -DvalidateModels=true did not enable validation')

// ---------- TP-23c: -DskipGenerateFrontendReact ----------
def (int e23c, String l23c) = run(model, 'verify-tp23c.log', ['install', '-DvalidateChecksum=false', '-DskipGenerateFrontendReact'])
Set<String> g23c = generatorsRun(l23c)
check(e23c == 0 && !g23c.any { it.startsWith('ui-react-') }, "TP-23c: ui-react generators ran: ${g23c}")
check(g23c.contains('psm-sdk') && g23c.any { it.startsWith('ui-typescript-rest-') } && g23c.any { it.startsWith('ui-e2e-') }, "TP-23c: other generators missing: ${g23c}")

// ---------- judo.sh -F switches (-DskipReact -DskipFrontendModel) ----------
def (int eF, String lF) = run(model, 'verify-skipfrontend.log', ['install', '-DvalidateChecksum=false', '-DskipReact', '-DskipFrontendModel'])
Set<String> gF = generatorsRun(lF)
check(eF == 0 && !gF.any { it.startsWith('ui-react-') || it.startsWith('ui-typescript-rest-') }, "-F: frontend generators ran: ${gF}")

// ---------- TP-23b: a hand-edited generated file passes only with -DvalidateChecksum=false ----------
File edited = Files.walk(new File(application, 'sdk/target/generated-sources').toPath()).filter { it.toString().endsWith('.java') }.findFirst().get().toFile()
edited << '\n// hand edit (verify.groovy TP-23b)\n'
def (int e23b, String l23b) = run(model, 'verify-tp23b.log', ['install', '-DvalidateChecksum=false', '-DskipGenerateFrontendReact', '-DskipGenerateServices', '-DskipGenerateE2E'])
check(e23b == 0, 'TP-23b: -DvalidateChecksum=false build failed on a hand-edited generated file')
edited << '\n// hand edit again\n'
def (int e23bStrict, String l23bStrict) = run(model, 'verify-tp23b-strict.log', ['install', '-DskipGenerateFrontendReact', '-DskipGenerateServices', '-DskipGenerateE2E'], false)
check(e23bStrict != 0 && l23bStrict.contains('manual changes'), 'TP-23b: checksum validation did not detect the hand edit')
edited.delete() // regenerated below
def (int eRegen, String lRegen) = run(model, 'verify-regenerate.log', ['install', '-DvalidateChecksum=false'])
check(eRegen == 0, 'regeneration after TP-23b failed')

// ---------- TP-23d / D4b: clean with -DskipModels keeps the model-generated sources ----------
def (int e23d, String l23d) = run(root, 'verify-tp23d.log', ['clean', 'install', '-DskipModels', '-pl', 'application/sdk,application/internal,application/rest'] + skips)
check(e23d == 0, 'TP-23d: clean install -DskipModels of sdk/internal/rest failed')
['sdk', 'internal', 'rest'].each { check(new File(application, "${it}/target/generated-sources/hu").isDirectory(), "TP-23d: ${it} generated sources deleted by clean") }

// ---------- TP-22: blank judo-tatami-pipeline-version fails at plugin resolution ----------
def (int e22, String l22) = run(model, 'verify-tp22.log', ['install', '-Djudo-tatami-pipeline-version='], false)
check(e22 != 0 && l22.contains('judo-pipeline-maven-plugin') && generatorsRun(l22).isEmpty(), 'TP-22: blank pipeline version did not fail before the pipeline')

println 'verify: TP-20..TP-24 passed'
return true
