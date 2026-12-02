plugins {
    `multiloader-loader`
    id("net.neoforged.moddev.legacyforge") version "2.0.149"
}

legacyForge {
    enable {
        forgeVersion = "${mod.mc}-${commonMod.dep("forge")}"
    }
}

dependencies {
    compileOnly("org.jetbrains:annotations:24.1.0")
    modImplementation("dev.isxander:yet-another-config-lib:${commonMod.dep("yacl")}-forge")
    implementation("me.xdrop:fuzzywuzzy:1.4.0")
    jarJar("me.xdrop:fuzzywuzzy:1.4.0")
    "additionalRuntimeClasspath"("me.xdrop:fuzzywuzzy:1.4.0")
}

legacyForge {
    runs {
        register("client") {
            client()
            ideName = "Forge Client (${project.path})"
        }
        register("server") {
            server()
            ideName = "Forge Server (${project.path})"
        }
    }

    parchment {
        commonMod.depOrNull("parchment")?.let {
            mappingsVersion = it
            minecraftVersion = commonMod.mc
        }
    }

    mods {
        register(commonMod.id) {
            sourceSet(sourceSets.main.get())
        }
    }
}

sourceSets.main {
    resources.srcDir("src/generated/resources")
}

tasks {
    jar {
        finalizedBy("reobfJar")
    }
}
// libs jar is reobfuscated in place
modrinth {
    uploadFile.set(tasks.jar.get())
    dependencies {
        required.project("yacl")
    }
}
tasks.named("modrinth") { dependsOn("reobfJar") }
