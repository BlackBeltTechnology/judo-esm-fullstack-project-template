/*
 * Invoker post-build checks of the custom-frontend fixture project (change project-local-toolchain, master D7/D13;
 * test-plan TP-51 .. TP-58). The project is Northwind generated with customFrontendDir=frontend-custom plus the
 * minimal fixture SPA in application/frontend-custom (src/test/resources/esm/variants/customfrontend); the main build
 * (invoker, "-T 4 package", the whole reactor with React actors: TP-58) has already run. Copied next to the generated
 * root pom by process-test-resources; not a template.
 *
 * The scenarios below run further Maven builds of the web-root module only (-pl application/web-root), inheriting the
 * outer build's Maven installation, local repository, settings and offline mode (script variables from the test pom),
 * with an unreachable npm registry so that any pnpm self-download fails visibly.
 */
import java.nio.file.Files
import java.util.zip.ZipFile

File root = basedir
File application = new File(root, 'application')
File fixture = new File(application, 'frontend-custom')
File webRoot = new File(application, 'web-root')
String mvnHome = System.getProperty('maven.home')
String mvn = new File(mvnHome, 'bin/mvn').absolutePath
String nodeVersion = '24.13.1' // the template default (ToolchainVersionsTest.NODE_DEFAULT)

def fail = { String message -> throw new AssertionError(message) }
String lastUnexpected = null // tail of the last nested build with an unexpected outcome (see run)
def check = { boolean condition, String message ->
    if (!condition) fail(lastUnexpected ? message + '\n' + lastUnexpected : message)
}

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

def tail = { File log, int count ->
    List<String> all = log.exists() ? log.readLines() : []
    (["---- last ${Math.min(count, all.size())} of ${all.size()} lines of ${log.absolutePath} ----".toString()]
            + all.takeRight(count) + ["---- end of ${log.name} ----".toString()]).join('\n')
}

/** Runs Maven in the project root, output to logName; returns [exitCode, log]. */
def run = { String logName, List<String> args, boolean expectSuccess = true ->
    File log = new File(root, logName)
    List<String> command = [mvn] + inherited + args
    ProcessBuilder pb = new ProcessBuilder(command).directory(root).redirectErrorStream(true).redirectOutput(log)
    pb.environment().put('npm_config_registry', 'http://127.0.0.1:9')
    int exit = pb.start().waitFor()
    println "verify: ${command.drop(1).join(' ')} -> ${exit}, see ${logName}"
    if ((exit == 0) != expectSuccess) {
        lastUnexpected = tail(log, 150)
        println lastUnexpected
    }
    [exit, log.text]
}
List<String> webRootOnly = ['-pl', 'application/web-root']

File runLog = new File(fixture, 'run.log')
def ran = { -> runLog.exists() ? runLog.readLines() : [] }
def scriptsRun = { -> ran().collect { it.split(' ')[0] } }
def resetFixture = {
    runLog.delete()
    ['test', 'lint', 'build', 'test:e2e'].each { new File(fixture, "fail-${it}").delete() }
}
/** Names and contents of the bundle jar of web-root. */
def bundle = { ->
    File[] jars = new File(webRoot, 'target').listFiles({ File f -> f.name.endsWith('.jar') && !f.name.contains('sources') } as FileFilter)
    check(jars != null && jars.length > 0, "no bundle jar in ${webRoot}/target")
    ZipFile zip = new ZipFile(jars[0])
    Map<String, String> entries = [:]
    zip.entries().each { e -> if (!e.directory) entries[e.name] = zip.getInputStream(e).getText('UTF-8') }
    zip.close()
    entries
}
File packageJson = new File(fixture, 'package.json')
String originalPackageJson = packageJson.text

// ---------- TP-51 / TP-58: the main build (-T 4 package) ----------
String main = new File(root, 'build.log').text
File nodeWebRoot = new File(root, '.nodejs/web-root/node/node')
File nodeShared = new File(root, '.nodejs/node/node')
check(nodeWebRoot.isFile(), 'TP-58: web-root toolchain missing under .nodejs/web-root')
check(nodeShared.isFile(), 'TP-58: frontend-react toolchain missing under .nodejs')
check(new File(root, '.nodejs/web-root/node/node_modules/pnpm/package.json').isFile(), 'TP-51: pnpm not installed under .nodejs/web-root')
List<String> firstRun = ran()
check(firstRun.any { it.startsWith('build ') && it.contains('.nodejs/web-root/') }, "TP-51: build did not run with the pnpm of .nodejs/web-root: ${firstRun}")
check(firstRun.any { it.startsWith('build ') && it.contains("node=v${nodeVersion}") }, "TP-51: build did not run on the pinned node ${nodeVersion}: ${firstRun}")
check(firstRun.any { it.startsWith('test ') }, "TP-52: package runs the frontend test script: ${firstRun}")
check(!firstRun.any { it.startsWith('test:e2e') || it.startsWith('lint') }, "TP-54: package must not run lint/e2e: ${firstRun}")
check(new File(fixture, 'dist/index.html').isFile(), 'TP-51: dist/index.html missing')
Map<String, String> entries = bundle()
check(entries['index.html']?.contains('fixture-frontend-index'), "TP-51: bundle lacks the fixture index.html: ${entries.keySet()}")
check(!entries.keySet().any { it.contains('bootstrap') }, "TP-51: default web-root content in the bundle: ${entries.keySet()}")
// BEGIN errorLines
/**
 * The lines of a Maven log that report a build error (contain 'ERROR'), without Maven's own model-validation reports
 * of third-party dependency POMs. While resolving a version range (here jaxb-runtime of application/karaf-features,
 * depending on the freshness of the local repository metadata) Maven prints
 *   [WARNING] The POM for <gav> is invalid, transitive dependencies (if any) will not be available: N problem(s) ...
 *   [ERROR] <problem>            (N lines, optionally after a blank line)
 * for POMs we do not control; they are not build errors. Only the N [ERROR] lines directly following such a warning are
 * dropped, every other ERROR line still counts.
 */
def errorLines = { String log ->
    List<String> errors = []
    int reported = 0 // [ERROR] problem lines still owed to the last "POM ... is invalid" warning
    log.readLines().each { String line ->
        def warning = line =~ /^\[WARNING\] The POM for \S+ is invalid, transitive dependencies.*?: (\d+) problems? (?:was|were) encountered/
        if (warning.find()) {
            reported = warning.group(1) as int
        } else if (line.trim().isEmpty()) {
            // a blank line between the warning and its problem lines does not end the report
        } else if (reported > 0 && line.startsWith('[ERROR]')) {
            reported--
        } else {
            reported = 0
            if (line.contains('ERROR')) errors << line
        }
    }
    errors
}
// END errorLines
List<String> mainErrors = errorLines(main)
check(mainErrors.isEmpty(), "main build log contains ERROR lines:\n${mainErrors.join('\n')}")

// ---------- TP-52: a failing frontend test fails the build in web-root test ----------
resetFixture()
new File(fixture, 'fail-test').text = 'x'
def (int e52, String l52) = run('verify-tp52.log', webRootOnly + ['test'], false)
check(e52 != 0 && l52.contains('fixture: test failed on request'), 'TP-52: a failing frontend test did not fail the build')
check((l52 =~ /on project .*web-root/).find(), 'TP-52: failure not in the web-root module')

// ---------- TP-53: both test-skip properties skip test and test:e2e, lint runs ----------
[['-DskipTests'], ['-Dmaven.test.skip=true']].each { List<String> skip ->
    [[], ['-Pcustom-frontend-e2e']].each { List<String> profile ->
        resetFixture()
        def (int e, String l) = run('verify-tp53.log', webRootOnly + ['verify'] + skip + profile)
        check(e == 0, "TP-53: verify ${skip} ${profile} failed")
        List<String> scripts = scriptsRun()
        check(!scripts.contains('test') && !scripts.contains('test:e2e'), "TP-53: ${skip} ${profile} ran tests: ${scripts}")
        check(scripts.contains('lint') && scripts.contains('build'), "TP-53: ${skip} ${profile}: lint/build did not run: ${scripts}")
    }
}
// -DskipTests=false must not turn into a skip
resetFixture()
def (int e53f, String l53f) = run('verify-tp53f.log', webRootOnly + ['verify', '-DskipTests=false'])
check(e53f == 0 && scriptsRun().contains('test'), "TP-53: -DskipTests=false skipped the frontend tests: ${scriptsRun()}")

// ---------- TP-54: test:e2e only with the profile ----------
resetFixture()
def (int e54a, String l54a) = run('verify-tp54a.log', webRootOnly + ['verify'])
check(e54a == 0 && scriptsRun().containsAll(['build', 'test', 'lint']) && !scriptsRun().contains('test:e2e'), "TP-54: verify without profile: ${scriptsRun()}")
resetFixture()
def (int e54b, String l54b) = run('verify-tp54b.log', webRootOnly + ['verify', '-Pcustom-frontend-e2e'])
check(e54b == 0 && scriptsRun().contains('test:e2e'), "TP-54: verify with the profile did not run test:e2e: ${scriptsRun()}")

// ---------- TP-55: a missing script fails the build naming it ----------
resetFixture()
packageJson.text = originalPackageJson.replace('    "lint": "node scripts/run.mjs lint",\n', '')
check(!packageJson.text.contains('"lint"'), 'TP-55: fixture rewrite failed')
def (int e55, String l55) = run('verify-tp55.log', webRootOnly + ['verify'], false)
check(e55 != 0 && l55.contains('lint'), 'TP-55: the missing lint script did not fail the build naming lint')
packageJson.text = originalPackageJson

// ---------- TP-56: a foreign packageManager never switches pnpm; a non-pnpm one is unsupported ----------
resetFixture()
packageJson.text = originalPackageJson.replace('"private": true,', '"private": true,\n  "packageManager": "pnpm@9.0.0",')
def (int e56a, String l56a) = run('verify-tp56a.log', webRootOnly + ['package'])
check(e56a == 0 && !l56a.contains('pnpm-9.0.0'), 'TP-56: pnpm@9.0.0 in packageManager broke or switched the build')
check(ran().any { it.startsWith('build ') && it.contains('.nodejs/web-root/') }, "TP-56: build did not run with the pinned pnpm: ${ran()}")
resetFixture()
packageJson.text = originalPackageJson.replace('"private": true,', '"private": true,\n  "packageManager": "yarn@4.0.0",')
def (int e56b, String l56b) = run('verify-tp56b.log', webRootOnly + ['package'], false)
check(e56b != 0, 'TP-56: a yarn packageManager must fail the build')
packageJson.text = originalPackageJson

// ---------- TP-57: skip with and without output ----------
resetFixture()
def (int e57a, String l57a) = run('verify-tp57a.log', webRootOnly + ['package'])   // builds dist
check(e57a == 0 && new File(fixture, 'dist/index.html').isFile(), 'TP-57: preparing dist failed')
runLog.delete()
def (int e57b, String l57b) = run('verify-tp57b.log', webRootOnly + ['package', '-DskipCustomFrontend'])
check(e57b == 0 && ran().isEmpty(), "TP-57: -DskipCustomFrontend ran frontend scripts: ${ran()}")
check(bundle()['index.html']?.contains('fixture-frontend-index'), 'TP-57: the existing dist was not packaged')
// judo.sh build -F passes these (see JudoShContractTest): the frontend-only skips plus -DskipCustomFrontend
def (int e57c, String l57c) = run('verify-tp57c.log', webRootOnly + ['package', '-DskipReact', '-DskipFrontendModel',
        '-DskipPrepareNodeJS', '-DskipCustomFrontend'])
check(e57c == 0 && ran().isEmpty(), "TP-57: the -F arguments ran frontend scripts: ${ran()}")

new File(fixture, 'dist').deleteDir()
def (int e57d, String l57d) = run('verify-tp57d.log', webRootOnly + ['clean', 'package', '-DskipCustomFrontend'])
check(e57d == 0, 'TP-57: -DskipCustomFrontend without output failed')
check(l57d.contains('frontend-custom/dist') && l57d.contains('./pnpmw -C application/frontend-custom run build'),
        'TP-57: no warning naming the missing directory and the build command')
Map<String, String> placeholder = bundle()
check(placeholder.keySet() as Set == ['index.html'] as Set || placeholder.keySet().every { it == 'index.html' || it.startsWith('META-INF') || it.endsWith('/') },
        "TP-57: bundle holds more than the placeholder page: ${placeholder.keySet()}")
check(placeholder['index.html'] && !placeholder['index.html'].contains('fixture-frontend-index')
        && placeholder['index.html'].toLowerCase().contains('not built'), 'TP-57: bundle lacks the placeholder page')
check(ran().isEmpty(), "TP-57: frontend scripts ran: ${ran()}")

println 'verify: TP-51 .. TP-58 passed'
return true
