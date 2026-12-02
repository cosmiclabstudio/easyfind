import net.fabricmc.loom.api.LoomGradleExtensionAPI

plugins {
    id("multiloader-common")
    id("net.fabricmc.fabric-loom-remap") version "1.19.7" apply false
    id("net.fabricmc.fabric-loom") version "1.19.7" apply false
}

// 26.1+ is unobfuscated, no remapping
val unobfuscated = commonMod.mc.versionAtLeast("26.1")
apply(plugin = if (unobfuscated) "net.fabricmc.fabric-loom" else "net.fabricmc.fabric-loom-remap")
val loom = the<LoomGradleExtensionAPI>()
val modCompileOnly = if (unobfuscated) "compileOnly" else "modCompileOnly"

// 26.1 renamed the gui render api, sources are written against the old names
// keep these specific, older versions get the reverse applied
stonecutter {
    replacements {
        listOf(
            "GuiGraphics" to "GuiGraphicsExtractor",
            "void render(" to "void extractRenderState(",
            "super.render(" to "super.extractRenderState(",
            "renderWidget(" to "extractWidgetRenderState(",
            "renderBackground(" to "extractBackground(",
            "renderListSeparators(" to "extractListSeparators(",
            "renderContent(" to "extractContent(",
            "renderSelection(" to "extractSelection(",
            "context.drawString(" to "context.text(",
            "context.renderItem(" to "context.item(",
            "context.renderItemDecorations(" to "context.itemDecorations(",
            "context.renderOutline(" to "context.outline(",
        ).forEach { (old, new) ->
            string(unobfuscated) { replace(old, new) }
        }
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

    modCompileOnly("net.fabricmc:fabric-loader:${commonMod.dep("fabric_loader")}")
    modCompileOnly("dev.isxander:yet-another-config-lib:${commonMod.dep("yacl")}-fabric")
    implementation("me.xdrop:fuzzywuzzy:1.4.0")
}

val commonJava: Configuration by configurations.creating {
    isCanBeResolved = false
    isCanBeConsumed = true
}

val commonResources: Configuration by configurations.creating {
    isCanBeResolved = false
    isCanBeConsumed = true
}

artifacts {
    afterEvaluate {
        val mainSourceSet = sourceSets.main.get()
        mainSourceSet.java.sourceDirectories.files.forEach {
            add(commonJava.name, it)
        }
        mainSourceSet.resources.sourceDirectories.files.forEach {
            add(commonResources.name, it)
        }
    }
}
