plugins {
    id("uxm.paper-plugin")
}

group = "com.uxplima"
version = project.findProperty("projectVersion")?.toString() ?: "0.0.1-SNAPSHOT"

uxplima {
    slug = "heads"
}

repositories {
    maven("https://repo.extendedclip.com/releases/")
}

dependencies {
    implementation(uxm.uxmlib.common)
    implementation(uxm.uxmlib.command)
    implementation(uxm.uxmlib.integration)
    implementation(uxm.uxmlib.bedrock)
    implementation(uxm.configurate.hocon)
    implementation(uxm.bstats.bukkit)
    compileOnly(uxm.placeholderapi)
}
