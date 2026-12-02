plugins {
    id("java")
    id("idea")
    id("multiloader-common")
    id("com.modrinth.minotaur")
}

val commonJava: Configuration by configurations.creating {
    isCanBeResolved = true
}
val commonResources: Configuration by configurations.creating {
    isCanBeResolved = true
}

dependencies {
    val commonPath = common.hierarchy.toString()
    compileOnly(project(path = commonPath))
    commonJava(project(path = commonPath, configuration = "commonJava"))
    commonResources(project(path = commonPath, configuration = "commonResources"))
}

tasks {
    compileJava {
        dependsOn(commonJava)
        source(commonJava)
    }

    processResources {
        dependsOn(commonResources)
        from(commonResources)
    }
}

// ./gradlew modrinth only prints what it would upload, add -Ppublish to really upload
modrinth {
    token = providers.environmentVariable("MODRINTH_TOKEN").orElse("dry-run") // only needed with -Ppublish
    projectId = "easyfind"
    versionNumber = project.version.toString()
    val loaderName = mapOf("neoforge" to "NeoForge").getOrElse(loader!!) { loader!!.upperCaseFirst() }
    versionName = "${commonMod.name} ${commonMod.version} for $loaderName ${commonMod.mc}"
    versionType = "release"
    gameVersions.addAll(commonMod.prop("publish.game_versions").split(",").map(String::trim))
    loaders.add(loader!!)
    changelog = rootProject.file("CHANGELOG.md").takeIf { it.exists() }?.readText() ?: ""
    debugMode = !project.hasProperty("publish")
}
