"""Create and verify a backup while Paper is stopped."""

from datetime import datetime, timezone
from pathlib import Path
import os
from zipfile import ZipFile, ZIP_DEFLATED


def snapshot():
    world = Path("BambuMC")
    if not (world / "level.dat").exists():
        raise SystemExit("Start BambuMC once before taking a backup.")
    directory = Path("backups")
    directory.mkdir(exist_ok=True)
    destination = directory / datetime.now(timezone.utc).strftime(
        "BambuMC-%Y%m%d-%H%M%S.zip"
    )
    draft = destination.with_suffix(".part")
    with (world / "session.lock").open("a+b") as lock:
        if os.name == "posix":
            import fcntl

            fcntl.lockf(lock, fcntl.LOCK_EX | fcntl.LOCK_NB)
        elif os.name == "nt":
            import msvcrt

            lock.seek(0)
            msvcrt.locking(lock.fileno(), msvcrt.LK_NBLCK, 1)
        with ZipFile(draft, "x", ZIP_DEFLATED) as archive:
            for root in [
                "BambuMC",
                "plugins",
                "config",
                "server.properties",
                "ops.json",
                "banned-ips.json",
                "banned-players.json",
                "whitelist.json",
            ]:
                path = Path(root)
                for file in path.rglob("*") if path.is_dir() else [path]:
                    if (
                        file.is_file()
                        and not file.is_symlink()
                        and file.name != "session.lock"
                    ):
                        archive.write(file)
        with ZipFile(draft) as archive:
            if archive.testzip() is not None:
                raise IOError("Backup failed verification")
        draft.replace(destination)
    print(destination)


if __name__ == "__main__":
    os.chdir(Path(__file__).resolve().parent)
    snapshot()
