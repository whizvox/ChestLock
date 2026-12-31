import java.time.LocalDateTime
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter

plugins {
  id("java-library")
  id("xyz.jpenilla.run-paper") version "3.1.0"
}

repositories {
  mavenCentral()
  maven("https://repo.papermc.io/repository/maven-public/")
}

dependencies {
  compileOnly("io.papermc.paper:paper-api:26.4.1.build.+")
  testImplementation(platform("org.junit:junit-bom:6.1.3"))
  testImplementation("org.junit.jupiter:junit-jupiter")
  testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}

java {
  toolchain.languageVersion = JavaLanguageVersion.of(25)
}

tasks.register("updateVersionRelease") {
  description = "Update the version release string to right now"
  doFirst {
    val timestamp = LocalDateTime.now(ZoneOffset.UTC).format(DateTimeFormatter.ofPattern("yyyy/MM/dd-HH:mm:ss"))
    val vrFile = file("${layout.projectDirectory}/src/main/resources/version_release.txt")
    vrFile.bufferedWriter().use { writer -> writer.write("$timestamp UTC") }
  }
}

tasks {
  runServer {
    // Configure the Minecraft version for our task.
    // This is the only required configuration besides applying the plugin.
    // Your plugin's jar (or shadowJar if present) will be used automatically.
    minecraftVersion("26.4.1")
    jvmArgs("-Xms2G", "-Xmx2G", "-Dcom.mojang.eula.agree=true")
  }

  processResources {
    val props = mapOf("version" to version)
    filesMatching("plugin.yml") {
      expand(props)
    }
  }
}
