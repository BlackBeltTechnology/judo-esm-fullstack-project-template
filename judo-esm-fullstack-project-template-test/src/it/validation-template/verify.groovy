/*
 * Invoker post-build check of one validation case (see pom.xml): the build failed at generation and its log names the
 * offending parameter(s). Template of target/it-src/validation/<case>/verify.groovy.
 */
String log = new File(basedir, 'build.log').text
String expect = "@EXPECT@"
assert log.contains('BUILD FAILURE') : 'the generation did not fail'
assert log.contains('ERROR') && log.contains(expect) : "the failure does not name ${expect}:\n" + log.readLines().takeRight(60).join('\n')
assert '@KEY@' == 'sdkmanJava' || log.contains('customFrontend') : 'the failure does not mention the custom frontend settings'
return true
