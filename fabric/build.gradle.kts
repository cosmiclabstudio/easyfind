import net.fabricmc.loom.api.LoomGradleExtensionAPI

plugins {
    `multiloader-loader`
    id("net.fabricmc.fabric-loom-remap") version "1.19.7" apply false
    id("net.fabricmc.fabric-loom") version "1.19.7" apply false
}

// 26.1+ is unobfuscated, no remapping
val unobfuscated = commonMod.mc.versionAtLeast("26.1")
apply(plugin = if (unobfuscated) "net.fabricmc.fabric-loom" else "net.fabricmc.fabric-loom-remap")
val loom = the<LoomGradleExtensionAPI>()
val modImplementation = if (unobfuscated) "implementation" else "modImplementation"
val modApi = if (unobfuscated) "api" else "modApi"

// fabric api 26.1 renamed key bindings to key mappings
stonecutter {
    replacements {
        string(unobfuscated) { replace("keybinding.v1.KeyBindingHelper", "keymapping.v1.KeyMappingHelper") }
        string(unobfuscated) { replace("KeyBindingHelper.registerKeyBinding(", "KeyMappingHelper.registerKeyMapping(") }
    }
}

dependencies {
    "minecraft"("com.mojang:minecraft:${commonMod.mc}")
    if (!unobfuscated) {
        "mappings"(loom.layered {
            officialMojangMappings()
            commonMod.depOrNull("parchment")?.let { parchmentVersion ->
                parchment("org.parchmentmc.data:parchment-${commonMod.mc}:$parchmentVersion@zip")
            }
        })
    }

    modImplementation("net.fabricmc:fabric-loader:${commonMod.dep("fabric_loader")}")
    modApi("net.fabricmc.fabric-api:fabric-api:${commonMod.dep("fabric_api")}+${commonMod.mc}")

    // Required dependencies
    modImplementation("com.terraformersmc:modmenu:${commonMod.dep("modmenu")}")
    modImplementation("dev.isxander:yet-another-config-lib:${commonMod.dep("yacl")}-fabric")
    implementation("me.xdrop:fuzzywuzzy:1.4.0")
    "include"("me.xdrop:fuzzywuzzy:1.4.0")
}

loom.runs.named("client") {
    client()
    configName = "Fabric Client"
    ideConfigGenerated(true)
}
loom.runs.named("server") {
    server()
    configName = "Fabric Server"
    ideConfigGenerated(true)
}

// remapped jar below 26.1, plain jar after
val releaseJar = tasks.named<AbstractArchiveTask>(if (unobfuscated) "jar" else "remapJar")
modrinth {
    uploadFile.set(releaseJar.get())
    dependencies {
        required.project("fabric-api")
        required.project("yacl")
        optional.project("modmenu")
    }
}
tasks.named("modrinth") { dependsOn(releaseJar) }
