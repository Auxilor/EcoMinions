import wiki.ecohub.gradle.modules.EcoModulesExtension

apply(plugin = "wiki.ecohub.eco-modules")

group = "wiki.ecohub"
version = rootProject.version

repositories {
    exclusiveContent {
        forRepository {
            maven("https://repo.codemc.org/repository/maven-public/") {
                metadataSources { artifact() }
            }
        }
        filter { includeModule("world.bentobox", "bentobox") }
    }
    exclusiveContent {
        forRepository {
            maven("https://nexus.iridiumdevelopment.net/repository/maven-releases/") {
                metadataSources { artifact() }
            }
        }
        filter { includeGroup("com.iridium") }
    }
}

dependencies {
    implementation(project(":eco-core:core-api"))

    compileOnly("io.papermc.paper:paper-api:1.21.11-R0.1-SNAPSHOT")
    compileOnly("wiki.ecohub:EcoShop:2027.01")
    compileOnly("wiki.ecohub:EcoItems:2027.01")
    compileOnly("com.bgsoftware:SuperiorSkyblockAPI:2026.4")
    compileOnly("world.bentobox:bentobox:3.27.0")
    compileOnly("com.iridium:IridiumSkyblock:4.1.9")
    compileOnly("com.github.angeschossen:LandsAPI:7.25.4") { isTransitive = false }

    testImplementation("io.papermc.paper:paper-api:1.21.11-R0.1-SNAPSHOT")
    testImplementation("org.junit.jupiter:junit-jupiter:6.1.3")
    testImplementation("io.mockk:mockk:1.14.13")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher:6.1.3")
}

configure<EcoModulesExtension> {
    use("menus", "progression", "recipe", "effects-system")
}

// Mirror compileOnly onto the test classpath so tests can reference eco types
// (e.g. Dispatcher) directly.
configurations.testImplementation.get().extendsFrom(configurations.compileOnly.get())

tasks.test {
    useJUnitPlatform()
    maxHeapSize = "1g"
    testLogging {
        events("passed", "skipped", "failed")
    }
}
