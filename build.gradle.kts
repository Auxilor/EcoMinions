import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import wiki.ecohub.gradle.modules.EcoModulesExtension

plugins {
    kotlin("jvm") version "2.5.0"
    id("java")
    id("java-library")
    id("maven-publish")
    id("com.gradleup.shadow") version "9.6.1"
    id("wiki.ecohub.eco-modules") version "1.0.0"
}

group = "wiki.ecohub"
version = findProperty("version")!!
val ecoApiVersion = findProperty("eco-api-version")

base {
    archivesName.set(project.name)
}

dependencies {
    implementation(project(path = ":eco-core:core-plugin", configuration = "shadow"))
}

configure<EcoModulesExtension> {
    use("menus", "progression", "recipe", "effects-system")
}

publishing {
    publications {
        // maven-private: the shaded plugin jar
        create<MavenPublication>("private") {
            // Not the API jar's name: EcoHub allows a version in only one of api/ and releases/.
            artifactId = "${rootProject.name}-plugin"
        }
        // api: the API jar
        create<MavenPublication>("release") {
            artifactId = rootProject.name
        }
    }
    repositories {
        maven {
            name = "EcoHub"
            // Uploads take no folder: RELEASE on the end of the username puts them in releases/.
            url = uri("https://ecohub.wiki/maven/")
            credentials {
                username = (findProperty("ecohubUsername") as String?)?.let { "${it}RELEASE" }
                password = findProperty("ecohubKey") as String?
            }
        }
        maven {
            name = "EcoHubApi"
            // The plain username puts them in api/.
            url = uri("https://ecohub.wiki/maven/")
            credentials {
                username = findProperty("ecohubUsername") as String?
                password = findProperty("ecohubKey") as String?
            }
        }
    }
}

// The API spans core-api and core-plugin, so the published jar merges both. It is
// the plain output, not shadowJar: shadowJar drops META-INF (taking the
// .kotlin_module with it, which hides every top-level declaration from the Kotlin
// compiler) and relocates kotlin.* into wiki.ecohub.libs.kotlin, which rewrites
// @kotlin.Metadata and makes the whole API read as Java.
val apiJar by tasks.registering(Jar::class) {
    archiveClassifier.set("api")

    listOf(":eco-core:core-api", ":eco-core:core-plugin").forEach { path ->
        from(project(path).tasks.named<Jar>("jar").map { zipTree(it.archiveFile) })
    }
}

// Neither publication is attached to a software component, so only the single jar
// and its pom are published - no sources, javadoc, or classified variants.
afterEvaluate {
    // shadowJar has the "all" classifier, but EcoHub looks for the jar without one.
    publishing.publications.named<MavenPublication>("private") {
        artifact(tasks.named("shadowJar")) {
            classifier = ""
        }
    }
    publishing.publications.named<MavenPublication>("release") {
        artifact(apiJar) {
            classifier = ""
        }
    }
}

tasks.register("publishToEcoHub") {
    dependsOn(
        "publishPrivatePublicationToEcoHubRepository",
        "publishReleasePublicationToEcoHubApiRepository",
    )
}

tasks.register<Copy>("dist") {
    dependsOn("shadowJar")
    from(tasks.named("shadowJar").map { it.outputs.files })
    into(layout.projectDirectory.dir("dist"))
    rename { "${rootProject.name}-${project.version}.jar" }
}

tasks.named("build") {
    finalizedBy("dist")
}

allprojects {
    apply(plugin = "java")
    apply(plugin = "kotlin")
    apply(plugin = "maven-publish")
    apply(plugin = "com.gradleup.shadow")

    repositories {
        mavenLocal()
        mavenCentral()

        maven("https://repo.papermc.io/repository/maven-public/")
        maven("https://ecohub.wiki/maven/api/")
        maven("https://repo.codemc.org/repository/nms/")
        maven("https://jitpack.io")
        maven("https://repo.bg-software.com/repository/api/")
    }

    dependencies {
        // eco/libreforge are declared per-module, NOT here: the published
        // core-api module must not see them.
        compileOnly("org.jetbrains:annotations:26.1.0")
        compileOnly("org.jetbrains.kotlin:kotlin-stdlib:2.5.0")
    }

    tasks {
        shadowJar {
            exclude("META-INF/**")
            relocate("kotlin", "wiki.ecohub.libs.kotlin") {
                exclude("kotlin.kotlin_builtins")
            }
        }

        compileKotlin {
            compilerOptions {
                jvmTarget = JvmTarget.JVM_21
            }
        }

        compileTestKotlin {
            compilerOptions {
                jvmTarget = JvmTarget.JVM_21
            }
        }

        compileJava {
            options.isDeprecation = true
            options.encoding = "UTF-8"
        }

        processResources {
            filesMatching(listOf("**plugin.yml", "**eco.yml")) {
                expand(
                    "version" to project.version,
                    "ecoApiVersion" to ecoApiVersion!!,
                    "pluginName" to rootProject.name
                )
            }
        }

        build {
            dependsOn(shadowJar)
        }

        withType<JavaCompile>().configureEach {
            options.release = 21
        }
    }

    java {
        withSourcesJar()
        toolchain {
            languageVersion = JavaLanguageVersion.of(25)
        }
    }
}
