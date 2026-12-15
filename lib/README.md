# Local dependencies (never downloaded by build)

Use JDK 27 x64 and Windows x64 binaries.

- lib/javafx/: reuse the same JavaFX SDK as AnaCat; copy its lib contents (JARs and DLLs), with matching native DLLs either here or in bin/. https://gluonhq.com/products/javafx/
- lib/clips/: CLIPSJNI.jar and CLIPSJNI.dll from the same CLIPS 6.4.2 distribution. https://sourceforge.net/projects/clipsrules/files/CLIPS/6.4.2/
- lib/sqlite/: one standard sqlite-jdbc-*.jar (with embedded natives). https://github.com/xerial/sqlite-jdbc/releases . If the selected version needs SLF4J, add matching slf4j-api and optionally slf4j-nop JARs here.

Do not rename downloaded versioned SQLite JARs. All local binary files are ignored by Git; a distribution bundles the actual local dependencies. Do not put secrets in these directories. Run tools/check-deps.ps1 to see missing files and SHA-256 fingerprints. Native compatibility is not established until tools/test.ps1 passes on the target machine.
