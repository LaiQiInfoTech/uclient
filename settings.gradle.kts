rootProject.name = "uclient"

include(":uclient-core")
include(":uclient-spring")

dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.PREFER_SETTINGS)
    repositories {
        mavenCentral()
    }
}
