plugins {
    application
    id("buildlogic.kotlin-conventions")
}

dependencies {
    implementation(project(":poi-workbook-helper"))
    implementation(project(":poi-workbook-helper-kotlin"))

    testImplementation(platform(libs.junit.bom))
    testImplementation(libs.junit.jupiter)
    testImplementation(libs.assertj.core)
    testRuntimeOnly(libs.junit.platform.launcher)
}

application {
    mainClass = "com.wesleyhome.poi.examples.Examples"
}

// The website shows the code of these tests, and draws the sheets in this file.
tasks.test {
    val demo = rootProject.layout.projectDirectory.file("website/data/demo.json").asFile
    inputs.file(demo).withPropertyName("websiteDemo").withPathSensitivity(PathSensitivity.NONE)
    systemProperty("website.demo", demo.path)
    systemProperty("website.created", layout.buildDirectory.file("website/demo.json").get().asFile.path)
}

val exampleWorkbooks = layout.buildDirectory.dir("workbooks")

tasks.named<JavaExec>("run") {
    description = "Writes the example workbooks to build/workbooks."
    args(exampleWorkbooks.get().asFile.path)
    systemProperty("java.awt.headless", "true")
}

// An example that no longer runs fails the build.
tasks.check {
    dependsOn(tasks.named("run"))
}

/**
 * Fails unless every Java and Kotlin sample in the documents is the code between the markers of the source it names, and
 * the documents together show every source that has the markers called [required].
 */
abstract class CheckSamples : DefaultTask() {
    @get:InputFiles
    @get:PathSensitive(PathSensitivity.RELATIVE)
    abstract val documents: ConfigurableFileCollection

    @get:InputFiles
    @get:PathSensitive(PathSensitivity.RELATIVE)
    abstract val sources: ConfigurableFileCollection

    @get:Input
    abstract val required: Property<String>

    // Only there so that Gradle can skip the task when nothing changed.
    @get:OutputFile
    abstract val marker: RegularFileProperty

    @TaskAction
    fun check() {
        if (documents.isEmpty) throw GradleException("There are no documents to check")
        val shown = documents.files.flatMap { check(it) }
        sources.files.filter { "// ${required.get()}:start" in it.readLines() && it.name !in shown }.forEach {
            throw GradleException("${documents.files.joinToString { document -> document.name }} do not show the sample in ${it.name}")
        }
        marker.get().asFile.writeText("")
    }

    /** Returns the names of the sources that the document shows. */
    private fun check(document: File): List<String> {
        val lines = document.readLines()
        // Any spelling of such a block, as ~~~java or ```Java title="x". Gradle scripts are marked as kts.
        val samples = lines.indices.filter { Regex("\\s*(`{3,}|~{3,})\\s*(java|kotlin)\\b.*", RegexOption.IGNORE_CASE).matches(lines[it]) }
        return samples.map { fence ->
            val name = Regex("<!-- sample: (\\S+) -->").matchEntire(lines.getOrElse(fence - 1) { "" })?.groupValues?.get(1)
                ?: throw GradleException("${document.name} line ${fence + 1}: write <!-- sample: Source.java --> above the sample")
            val source = sources.files.singleOrNull { it.name == name }
                ?: throw GradleException("${document.name} line $fence: there is no example $name")
            val expected = source.readLines().dropWhile { !START.matches(it) }.drop(1).takeWhile { !END.matches(it) }
            if (expected.isEmpty()) throw GradleException("$name has no code between // readme:start or // skill:start and its end")
            val actual = lines.drop(fence + 1).takeWhile { !it.trim().startsWith(lines[fence].trim().take(3)) }
            if (expected != actual) {
                val at = (0..maxOf(expected.size, actual.size)).first { expected.getOrNull(it) != actual.getOrNull(it) }
                throw GradleException(
                    "${document.name} line ${fence + 2 + at} differs from $name. Copy the code between its markers.\n" +
                        "  document: ${actual.getOrNull(at) ?: "(end)"}\n  source: ${expected.getOrNull(at) ?: "(end)"}"
                )
            }
            name
        }
    }

    private companion object {
        val START = Regex("// (readme|skill):start")
        val END = Regex("// (readme|skill):end")
    }
}

val checkReadmeSamples = tasks.register<CheckSamples>("checkReadmeSamples") {
    group = "verification"
    description = "Checks that the samples in the README are the same as the examples that run."
    documents.from(rootProject.layout.projectDirectory.file("README.md"))
    sources.from(layout.projectDirectory.dir("src/main").asFileTree)
    required = "readme"
    marker = layout.buildDirectory.file("checkReadmeSamples/ok")
}

val checkSkillSamples = tasks.register<CheckSamples>("checkSkillSamples") {
    group = "verification"
    description = "Checks that the samples in the skill for coding agents are the same as the examples that run."
    documents.from(rootProject.layout.projectDirectory.dir("agent-plugin/skills").asFileTree.matching { include("**/*.md") })
    sources.from(layout.projectDirectory.dir("src/main").asFileTree)
    required = "skill"
    marker = layout.buildDirectory.file("checkSkillSamples/ok")
}

/** Fails unless the README, the skill for coding agents and the manifests of its plugin name the same version of the library. */
abstract class CheckShownVersions : DefaultTask() {
    @get:InputFiles
    @get:PathSensitive(PathSensitivity.RELATIVE)
    abstract val documents: ConfigurableFileCollection

    // Only there so that Gradle can skip the task when nothing changed.
    @get:OutputFile
    abstract val marker: RegularFileProperty

    @TaskAction
    fun check() {
        val patterns = listOf(
            Regex("com\\.wesleyhome\\.poi:poi-workbook-helper(?:-kotlin)?:([\\w.-]+)"),
            Regex("<version>([^<]+)</version>"),
            Regex("\"version\": \"([^\"]+)\""),
            Regex("(?:describes\\s+version|newer version than) (\\d+\\.\\d+\\.\\d+)")
        )
        val shown = documents.files.associateWith { file ->
            val text = file.readText()
            patterns.flatMap { pattern -> pattern.findAll(text).map { it.groupValues[1] } }.toSet()
        }
        shown.filterValues { it.isEmpty() }.keys.firstOrNull()?.let { throw GradleException("${it.path} names no version") }
        if (shown.values.flatten().toSet().size != 1) {
            throw GradleException("These have to name the same version:\n" + shown.entries.joinToString("\n") { (file, versions) -> "  ${file.path}: ${versions.joinToString()}" })
        }
        marker.get().asFile.writeText("")
    }
}

val checkShownVersions = tasks.register<CheckShownVersions>("checkShownVersions") {
    group = "verification"
    description = "Checks that the README and the plugin for coding agents name the same version."
    val root = rootProject.layout.projectDirectory
    documents.from(
        root.file("README.md"),
        root.file("agent-plugin/plugin.json"),
        root.file("agent-plugin/.claude-plugin/plugin.json"),
        root.file("agent-plugin/skills/poi-workbook-helper/SKILL.md")
    )
    marker = layout.buildDirectory.file("checkShownVersions/ok")
}

tasks.check {
    dependsOn(checkReadmeSamples, checkSkillSamples, checkShownVersions)
}
