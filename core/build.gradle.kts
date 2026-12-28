plugins {
    `java-library`
    id("com.gradleup.shadow") version "9.2.2"
}

java {
    toolchain {
        languageVersion.set(JavaLanguageVersion.of(21))
    }
}

repositories {
    mavenCentral()
}

dependencies {
    implementation("org.tomlj:tomlj:1.1.1")

    testImplementation("org.junit.jupiter:junit-jupiter:5.11.4")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher:1.11.4")
}

tasks.test {
    useJUnitPlatform()
}

tasks.shadowJar {
    archiveClassifier.set("shadowed")
    relocate("org.tomlj", "io.github.odieusg.gadgetsatchel.shadow.org.tomlj")
    relocate("org.antlr.v4.runtime", "io.github.odieusg.gadgetsatchel.shadow.org.antlr.v4.runtime")
    exclude("org/checkerframework/**")
}

val generatedSourceDirectory = layout.buildDirectory.dir("generated/sources/modMetadata/java")

sourceSets {
    main {
        java.srcDir(generatedSourceDirectory)
    }
}

val generateModMetadata = tasks.register("generateModMetadata") {
    val modId = providers.gradleProperty("mod_id")
    val modName = providers.gradleProperty("mod_name")
    val modVersion = providers.gradleProperty("mod_version")

    inputs.property("mod_id", modId)
    inputs.property("mod_name", modName)
    inputs.property("mod_version", modVersion)
    outputs.dir(generatedSourceDirectory)

    doLast {
        val generatedSourceRoot = generatedSourceDirectory.get().asFile
        if (generatedSourceRoot.exists() && !generatedSourceRoot.deleteRecursively()) {
            throw GradleException("Could not clear generated core source directory: $generatedSourceRoot")
        }

        val sourceFile = generatedSourceDirectory.get()
            .file("io/github/odieusg/gadgetsatchel/core/GadgetSatchel.java")
            .asFile
        sourceFile.parentFile.mkdirs()
        sourceFile.writeText(
            """
            package io.github.odieusg.gadgetsatchel.core;

            public final class GadgetSatchel {
                public static final String MOD_ID = "${modId.get()}";
                public static final String MOD_NAME = "${modName.get()}";
                public static final String MOD_VERSION = "${modVersion.get()}";

                private GadgetSatchel() {
                }

                public static String loadMessage(String loader, String minecraftVersion) {
                    return MOD_NAME + " loaded (" + loader + " for Minecraft " + minecraftVersion + ")";
                }
            }
            """.trimIndent() + "\n"
        )
    }
}

tasks.named<JavaCompile>("compileJava") {
    dependsOn(generateModMetadata)
}

// The item resource pack, zipped from /pack with fixed timestamps so its SHA-1 only changes
// when the pack's files change. The mod hands it to players as they join.
val packZip = tasks.register<Zip>("packZip") {
    from(rootProject.file("pack"))
    archiveFileName.set(providers.gradleProperty("mod_id").map { "$it-pack.zip" })
    destinationDirectory.set(layout.buildDirectory.dir("generated/pack"))
    isPreserveFileTimestamps = false
    isReproducibleFileOrder = true
}

tasks.named<ProcessResources>("processResources") {
    from(packZip)
}
