BUILD
1. Install JDK 25.
2. Edit gradle.properties: set minecraft_version, loader_version, fabric_api_version
   from https://fabricmc.net/develop (choose your exact Minecraft version).
3. This zip has no Gradle wrapper. Either run `gradle wrapper --gradle-version latest`
   (needs Gradle installed), or copy gradlew, gradlew.bat and the gradle/ folder from the
   Fabric example mod (github.com/FabricMC/fabric-example-mod) into this folder.
4. Run:  ./gradlew build     (Windows: gradlew.bat build)
5. Jar is in build/libs/collectall-1.0.0.jar  (NOT the -sources jar).
6. Put it in your CurseForge profile's mods folder with Fabric Loader + Fabric API.

USE
Open Orders -> Collect Items, press J. Press J again to stop.

NO INSTALL OPTION (GitHub builds the jar for you)
1. Make a free GitHub repo, upload everything in this folder (including the hidden .github folder).
2. Go to the Actions tab -> "build" -> Run workflow.
3. When it finishes, download the "collectall-jar" artifact. Unzip it to get the .jar.
