plugins {
    `multiloader-loader`
    id("net.neoforged.moddev") version "2.0.149"
}

neoForge {
    enable {
        version = commonMod.dep("neoforge")
        // skip decompiling on 26.x, saves a lot of setup time
        isDisableRecompilation = commonMod.mc.versionAtLeast("26.1")
    }
}

dependencies {
    implementation("dev.isxander:yet-another-config-lib:${commonMod.dep("yacl")}-neoforge")
    implementation("me.xdrop:fuzzywuzzy:1.4.0")
    jarJar("me.xdrop:fuzzywuzzy:1.4.0")
    // not needed on 1.21.11+
    if (!commonMod.mc.versionAtLeast("1.21.11")) "additionalRuntimeClasspath"("me.xdrop:fuzzywuzzy:1.4.0")
}

neoForge {
    runs {
        register("client") {
            client()
            ideName = "NeoForge Client (${project.path})"
        }
        register("server") {
            server()
            ideName = "NeoForge Server (${project.path})"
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
modrinth {
    uploadFile.set(tasks.jar.get())
    dependencies {
        required.project("yacl")
    }
}
tasks.named("modrinth") { dependsOn(tasks.jar) }
