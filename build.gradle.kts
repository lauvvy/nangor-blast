plugins {
    application
}

group = "nangorblast"
version = "0.1.0"

repositories {
    mavenCentral()
}

val libGdxVersion = "1.14.2"
val mainSource = sourceSets.main.get()
val gui = sourceSets.create("gui") {
    compileClasspath += mainSource.output
    runtimeClasspath += mainSource.output
}

configurations[gui.implementationConfigurationName].extendsFrom(configurations.implementation.get())
configurations[gui.runtimeOnlyConfigurationName].extendsFrom(configurations.runtimeOnly.get())

dependencies {
    implementation("org.jline:jline:3.30.17")
    implementation("org.slf4j:slf4j-api:2.0.16")
    runtimeOnly("ch.qos.logback:logback-classic:1.5.12")

    add(gui.implementationConfigurationName, "com.badlogicgames.gdx:gdx:$libGdxVersion")
    add(gui.implementationConfigurationName, "com.badlogicgames.gdx:gdx-backend-lwjgl3:$libGdxVersion")
    add(gui.implementationConfigurationName, "com.badlogicgames.gdx:gdx-freetype:$libGdxVersion")
    add(gui.runtimeOnlyConfigurationName, "com.badlogicgames.gdx:gdx-platform:$libGdxVersion:natives-desktop")
    add(gui.runtimeOnlyConfigurationName, "com.badlogicgames.gdx:gdx-freetype-platform:$libGdxVersion:natives-desktop")

    testImplementation(platform("org.junit:junit-bom:5.11.3"))
    testImplementation("org.junit.jupiter:junit-jupiter")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}

sourceSets.test {
    compileClasspath += gui.output + gui.compileClasspath
    runtimeClasspath += gui.output + gui.runtimeClasspath
}

application {
    mainClass = "nangorblast.app.Main"
}

distributions {
    main {
        contents {
            from("config") {
                into("config")
                exclude(".gitkeep")
            }
        }
    }
}

tasks.register<JavaExec>("runGui") {
    group = "application"
    description = "Opens the Nangor Blast 3D desktop window."
    classpath = gui.runtimeClasspath
    mainClass.set("nangorblast.app.DesktopMain")
    if (System.getProperty("os.name").startsWith("Mac")) {
        jvmArgs("-XstartOnFirstThread")
    }
}

tasks.withType<JavaCompile>().configureEach {
    options.release = 21
    options.encoding = "UTF-8"
    // CLAUDE.md: zero warnings from -Xlint:all, so a warning fails the build.
    options.compilerArgs.addAll(listOf("-Xlint:all", "-Werror"))
}

tasks.test {
    useJUnitPlatform()
}
