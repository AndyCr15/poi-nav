import java.util.Properties

pluginManagement {
    repositories {
        gradlePluginPortal()
        google()
        mavenCentral()
    }
}

// gradleProperty() does not read local.properties. Load it so karoo-ext
// resolves with gpr.user and gpr.key from that gitignored file.
val localProperties = Properties().apply {
    val localPropertiesFile = file("local.properties")
    if (localPropertiesFile.exists()) {
        localPropertiesFile.inputStream().use { load(it) }
    }
}

fun credential(propertyName: String, envName: String): String {
    localProperties.getProperty(propertyName)?.takeIf { it.isNotBlank() }?.let { return it }
    providers.gradleProperty(propertyName).orNull?.takeIf { it.isNotBlank() }?.let { return it }
    // Windows always defines USERNAME. Only treat it as a GitHub login when TOKEN is set too.
    val fromEnv = System.getenv(envName)?.takeIf { it.isNotBlank() }
    val tokenIsSet = !System.getenv("TOKEN").isNullOrBlank()
    if (fromEnv != null && (envName != "USERNAME" || tokenIsSet)) {
        return fromEnv
    }
    error(
        "Missing $propertyName. Add gpr.user and gpr.key to local.properties " +
            "so karoo-ext can be resolved from GitHub Packages.",
    )
}

dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
        // karoo-ext from Github Packages
        maven {
            url = uri("https://maven.pkg.github.com/hammerheadnav/karoo-ext")
            credentials {
                username = credential("gpr.user", "USERNAME")
                password = credential("gpr.key", "TOKEN")
            }
        }
    }
}

rootProject.name = "poi-nav"
include("app")
