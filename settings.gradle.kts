rootProject.name = "uclient"

include(":uclient-core")
include(":uclient-spring")

if (file("../_sub/base/settings.gradle.kts").isFile) {
    includeBuild("../_sub/base")
}

dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.PREFER_SETTINGS)
    repositories {
        mavenLocal {
            content { includeModule("cn.firco", "base") }
        }
        mavenCentral()
    }
}
