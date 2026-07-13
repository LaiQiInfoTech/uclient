plugins {
    `java-library`
}

dependencies {
    implementation("com.github.ben-manes.caffeine:caffeine")
    implementation("com.squareup.okhttp3:okhttp:5.4.0")
    implementation("com.auth0:java-jwt:4.5.2")
    implementation("com.fasterxml.jackson.core:jackson-databind")
    implementation("com.fasterxml.jackson.datatype:jackson-datatype-jsr310")
    implementation("jakarta.validation:jakarta.validation-api")
    implementation("org.apache.commons:commons-lang3")
    implementation("org.slf4j:slf4j-api")

    testImplementation("org.springframework.boot:spring-boot-starter-test")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}
