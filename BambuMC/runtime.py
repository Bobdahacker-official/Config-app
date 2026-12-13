"""Build the server plugin against the exact API bundled by Paper."""

import os
from pathlib import Path
import subprocess
from tempfile import TemporaryDirectory
from zipfile import ZipFile, ZIP_DEFLATED


def compile_plugin():
    target = Path("plugins/BambuMC.jar")
    with TemporaryDirectory() as folder:
        temp = Path(folder)
        classes = temp / "classes"
        classes.mkdir()
        subprocess.run(
            ["java", "-Dpaperclip.patchonly=true", "-jar", "paper.jar"], check=True
        )
        jars = [str(path) for path in Path("libraries").rglob("*.jar")]
        jars.extend(["plugins/TAB.jar", "plugins/Vault.jar", "plugins/EssentialsX.jar"])
        subprocess.run(
            [
                "javac",
                "-proc:none",
                "-encoding",
                "UTF-8",
                "-cp",
                os.pathsep.join(jars),
                "-d",
                str(classes),
                "BambuMC.java",
                "Models.java",
                "PrintShop.java",
                "OwnerPanel.java",
                "RouteRepair.java","Guides.java","Tycoon.java","District.java","Records.java",
            ],
            check=True,
        )
        draft = target.with_suffix(".tmp")
        with ZipFile(draft, "w", ZIP_DEFLATED) as plugin:
            plugin.write("plugin.yml")
            plugin.write("routes.txt")
            for source in classes.rglob("*.class"):
                plugin.write(source, source.relative_to(classes))
        draft.replace(target)


def install_plugin():
    import hashlib
    import shutil

    source = Path("dist/BambuMC.jar")
    digest = "b5bf182ee1734ef8abde24d53230186bfc792729e8e9ec298d870edfb28edfd2"
    if hashlib.sha256(source.read_bytes()).hexdigest() != digest:
        raise ValueError("BambuMC.jar checksum mismatch")
    draft = Path("plugins/BambuMC.tmp")
    shutil.copyfile(source, draft)
    draft.replace("plugins/BambuMC.jar")
