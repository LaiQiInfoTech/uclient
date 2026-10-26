val javaVersion = providers.gradleProperty("javaVersion").get().toInt()
val springBootVersion = providers.gradleProperty("springBootVersion").get()

subprojects {
    group = "dev.w0fv1"
    version = providers.gradleProperty("uclientVersion").get()

    plugins.withType<JavaLibraryPlugin> {
        project.extensions.configure<JavaPluginExtension> {
            toolchain.languageVersion.set(JavaLanguageVersion.of(javaVersion))
        }

        tasks.withType<JavaCompile> {
            options.encoding = "UTF-8"
            options.compilerArgs.add("-proc:full")
            options.compilerArgs.add("-parameters")
            options.compilerArgs.addAll(listOf("-Xlint:deprecation", "-Xlint:unchecked"))
        }

        tasks.withType<Test> {
            useJUnitPlatform()
            defaultCharacterEncoding = "UTF-8"
        }

        project.dependencies {
            val bootBom = platform("org.springframework.boot:spring-boot-dependencies:$springBootVersion")

            add("api", bootBom)
            add("implementation", bootBom)
            add("annotationProcessor", bootBom)
            add("testAnnotationProcessor", bootBom)
            add("compileOnly", "org.projectlombok:lombok")
            add("annotationProcessor", "org.projectlombok:lombok")
            add("testCompileOnly", "org.projectlombok:lombok")
            add("testAnnotationProcessor", "org.projectlombok:lombok")
        }
    }
}
