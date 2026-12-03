dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
    }
    versionCatalogs {
        create("libs") {
            from(files("ink/gradle/libs.versions.toml"))
        }
    }
}

rootProject.name = "inkLineOS"

includeBuild("ink") {
    dependencySubstitution {
        substitute(module("io.github.andreygladkov:ink-ui")).using(project(":ink-ui"))
    }
}

include(":inklineos-settings")
