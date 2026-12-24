plugins {
    `java-library`
}

dependencies {
    api("cn.firco:base:0.0.1-SNAPSHOT")
    implementation("com.squareup.okhttp3:okhttp:5.4.0")
    implementation("com.auth0:java-jwt:4.6.0")
    api("tools.jackson.core:jackson-databind")
    implementation("jakarta.validation:jakarta.validation-api")
    api("org.jspecify:jspecify")
    implementation("org.apache.commons:commons-lang3")
    implementation("org.jsoup:jsoup:1.23.1")
    implementation("org.slf4j:slf4j-api")

    testImplementation("org.springframework.boot:spring-boot-starter-test")
    testImplementation("com.squareup.okhttp3:mockwebserver:5.4.0")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}
