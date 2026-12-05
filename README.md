<h1 align="center">NEW LINKS - SKID SOLUTIONS GIT</h1>
<h2 align="center">
  All repositories: <a href="https://git.skidsolutions.xyz/Skid-Technology">https://git.skidsolutions.xyz/Skid-Technology</a><br>
  This repository: <a href="https://git.skidsolutions.xyz/Skid-Technology/OpenAAC2">https://git.skidsolutions.xyz/Skid-Technology/OpenAAC2</a>
</h2>

<hr>

<p align="center">
  <img src="assets/ss.png" alt="Skid Solutions Banner" width="350" />
  <br><br>
  <a href="https://discord.gg/skidsolutions">
    <img src="https://img.shields.io/badge/Discord-Skid%20Solutions-18181b?style=for-the-badge&logo=discord&logoColor=ffffff&labelColor=09090b" alt="Discord" />
  </a>
  <img src="assets/version.svg" alt="Version 2.1.1" />
  <img src="https://img.shields.io/badge/Java-17-3f3f46?style=for-the-badge&logo=openjdk&logoColor=ffffff&labelColor=09090b" alt="Java 17" />
  <img src="https://img.shields.io/badge/Gradle-8.14.3-52525b?style=for-the-badge&logo=gradle&logoColor=ffffff&labelColor=09090b" alt="Gradle 8.14.3" />
</p>

<p align="center">
  <a href="https://discord.gg/skidsolutions">https://discord.gg/skidsolutions</a>
</p>

<p align="center">
  <img src="assets/divider.svg" alt="" width="720" />
</p>

<p align="center">
  <img src="assets/jak.jpg" alt="jak" height="150" />
  <img src="assets/hack.jpg" alt="hack" height="150" />
  <img src="assets/deobf2.png" alt="deobf2" height="150" />
  <img src="assets/deobf.jpg" alt="deobf" height="150" />
</p>

<p align="center">
  <sub>This is NOT a recreation nor a remake.</sub>
</p>

<p align="center">
  <img src="assets/divider.svg" alt="" width="720" />
</p>

## How to build

### Prerequisites
- **Java Development Kit**: JDK 17 (the Gradle wrapper 8.14.3 does not run on newer JDKs)

### Building OpenAAC2

Run from this folder:

```powershell
$env:JAVA_HOME = "C:\Program Files\Java\jdk-17"

.\gradlew.bat clean prepareIde build
```

Generated `build/libs/`:
- `AAC2-2.1.1-java17.jar`
- `AAC2-2.1.1-plain.jar`
- `AAC2-2.1.1-sources.jar`

### Usage

Place `build/libs/AAC2-2.1.1-java17.jar` alongside **ProtocolLib** in your Spigot `1.10` server's `plugins/` directory.

## Credits

- **konsolas** - Original author of AAC 2.1.1.
