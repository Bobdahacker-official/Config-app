"""Pin the exact TAB 26.4 source change and Vault / EssentialsX builds."""

import json
import os
import re
import subprocess
import zipfile
from pathlib import Path
from tempfile import TemporaryDirectory

OWNER = "c3976162-aab5-4cc6-85ad-70ae0ac5149b"
UPSTREAM = "https://raw.githubusercontent.com/NEZNAMY/TAB/ef2e14495e0131d688fdc36e45dc35bab4771428/"
MAVEN = "https://repo.maven.apache.org/maven2/org/"
SOURCES = {
    "ServerVersionInfo.java": (
        UPSTREAM
        + "bukkit/src/main/java/me/neznamy/tab/platforms/bukkit/ServerVersionInfo.java",
        "8ff1463fc0baeb2be793a8ebdf180690eddf804b3ba69ecc4f52224d43b4c461",
    ),
    "ProtocolVersion.java": (
        UPSTREAM + "shared/src/main/java/me/neznamy/tab/shared/ProtocolVersion.java",
        "febe84e28b60b140c2ab19d48a547a0ceb983576cdf49d90b77bd0a1f7d6dbc2",
    ),
    "lombok.jar": (
        MAVEN + "projectlombok/lombok/1.18.42/lombok-1.18.42.jar",
        "3488a4e9994c26596baaceebee58cad36a50e3bdaec5be72b5834d3c3b560306",
    ),
    "annotations.jar": (
        MAVEN + "jetbrains/annotations/26.0.2/annotations-26.0.2.jar",
        "2037be378980d3ba9333e97955f3b2cde392aa124d04ca73ce2eee6657199297",
    ),
    "tab-base.jar": (
        "https://github.com/NEZNAMY/TAB/releases/download/6.2.1/TAB.v6.2.1.jar",
        "0b6a21af6fd3b113c05821daaed00ff92234a84ca94b29b3aec0ef1bd313b8a9",
    ),
}


def build_tab(download):
    cache = Path("cache")
    for file, args in SOURCES.items():
        download(cache / file, *args)
    target = Path("plugins/TAB.jar")
    if target.exists() and all(
        target.stat().st_mtime > (cache / f).stat().st_mtime for f in SOURCES
    ):
        return
    subprocess.run(
        ["java", "-Dpaperclip.patchonly=true", "-jar", "paper.jar"], check=True
    )
    with TemporaryDirectory() as temp:
        jars = [cache / n for n in SOURCES if n.endswith(".jar")] + list(
            Path("libraries").rglob("*.jar")
        )
        subprocess.run(
            [
                "javac",
                "-cp",
                os.pathsep.join(map(str, jars)),
                "-processorpath",
                "cache/lombok.jar",
                "-d",
                temp,
                "cache/ProtocolVersion.java",
                "cache/ServerVersionInfo.java",
            ],
            check=True,
        )
        changes = {
            file.relative_to(temp).as_posix(): file.read_bytes()
            for file in Path(temp).rglob("*.class")
        }
        draft = target.with_suffix(".tmp")
        with zipfile.ZipFile(cache / "tab-base.jar") as src, zipfile.ZipFile(
            draft, "w"
        ) as out:
            for item in src.infolist():
                out.writestr(item, changes.get(item.filename, src.read(item)))
        draft.replace(target)


def setup(download):
    download(
        Path("plugins/Vault.jar"),
        "https://github.com/MilkBowl/Vault/releases/download/1.7.3/Vault.jar",
        "a6b5ed97f43a5cf5bbaf00a7c8cd23c5afc9bd003f849875af8b36e6cf77d01d",
    )
    download(
        Path("plugins/EssentialsX.jar"),
        "https://repo.essentialsx.net/snapshots/net/essentialsx/EssentialsX/2.22.1-SNAPSHOT/EssentialsX-2.22.1-20261208.193938-28.jar",
        "a045b4b8dfde80b02c8f65ad1919efd1edb133f745766ac46b589533d5671c03",
    )
    build_tab(download)
    folder = Path("plugins/TAB")
    folder.mkdir(exist_ok=True)
    if not (folder / "config.yml").exists():
        with zipfile.ZipFile("plugins/TAB.jar") as jar:
            config = jar.read("config/config.yml").decode().replace("\r", "")
        config = re.sub(
            r"(?ms)^header-footer:.*?(?=^tablist-name-formatting:)",
            """header-footer:
  enabled: true
  designs:
    default:
      header:
        - "&a&lBambuMC &8| &f%online% online"
        - "&b%bm_rank% &7• &6%bm_coins% coins &7• &a%bm_points% points"
      footer:
        - "&f/print &7• &f/wheel &7• &f/giftcoins"
""",
            config,
        )
        config = re.sub(
            r"(?ms)^scoreboard:.*?(?=^layout:)",
            """scoreboard:
  enabled: true
  toggle-command: /sb
  remember-toggle-choice: true
  hidden-by-default: false
  delay-on-join-milliseconds: 500
  scoreboards:
    bambu:
      title: "&a&lBambuMC"
      lines:
        - "&7Rank &f%bm_rank%"
        - "&6Coins &f%bm_coins%"
        - "&aPoints &f%bm_points%"
        - "&bSpeed &f%bm_speed%"
        - "&7/print  /wheel"
""",
            config,
        )
        (folder / "config.yml").write_text(config)
        (folder / "groups.yml").write_text(
            '_DEFAULT_:\n  tabprefix: "&a%bm_rank% &8· &f"\n  customtabname: "%player%"\n'
        )
    ops = Path("ops.json")
    entries = json.loads(ops.read_text()) if ops.exists() else []
    entry = {
        "uuid": OWNER,
        "name": "ItzRedirecttt",
        "level": 4,
        "bypassesPlayerLimit": True,
    }
    if entry not in entries:
        entries = [row for row in entries if row.get("uuid") != OWNER]
        temp = ops.with_suffix(".tmp")
        temp.write_text(json.dumps(entries + [entry], indent=2))
        temp.replace(ops)
