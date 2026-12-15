# Local dependencies (never downloaded by build)

Use JDK 21 x64 and Windows x64 binaries.

- lib/javafx/: copy the contents of the JavaFX 21 SDK's lib directory (all JARs and DLLs). https://gluonhq.com/products/javafx/
- lib/clips/: CLIPSJNI.jar and CLIPSJNI.dll from the same CLIPS 6.4.2 distribution. https://sourceforge.net/projects/clipsrules/files/CLIPS/6.4.2/
- lib/sqlite/: one standard sqlite-jdbc-*.jar (with embedded natives). https://github.com/xerial/sqlite-jdbc/releases . If the selected version needs SLF4J, add matching slf4j-api and optionally slf4j-nop JARs here.

Do not rename downloaded versioned SQLite JARs. All local binary files are ignored by Git; a distribution bundles the actual local dependencies. Do not put secrets in these directories. Run tools/check-deps.ps1 to see missing files and SHA-256 fingerprints. Native compatibility is not established until tools/test.ps1 passes on the target machine.
