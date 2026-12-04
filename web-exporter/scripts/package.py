"""Copy deployable sources and documentation to dist, without ZIP archives."""
from pathlib import Path
from shutil import copy2

folder = Path(__file__).resolve().parent.parent
sources = [
    "Code.gs", "Forge.gs", "Index.html", "Export.html", "Error.html",
    "Pdf.html", "KeySetup.html", "appsscript.json",
]
files = [folder / "src" / name for name in sources]
files += [folder / "README.md", folder / "THIRD_PARTY_LICENSE.txt"]
files += [folder / "docs" / "GUIDA_TECNICA.md", folder / "assets" / "presentation.svg"]
for path in files:
    if not path.is_file():
        raise FileNotFoundError(path)
output = folder / "dist"
for path in files:
    target = output / path.relative_to(folder)
    target.parent.mkdir(parents=True, exist_ok=True)
    copy2(path, target)
    if target.read_bytes() != path.read_bytes():
        raise RuntimeError("Copia non valida: " + str(target))
previous_archive = output / "web-exporter-v3.zip"
if previous_archive.is_file():
    previous_archive.unlink()
print("File di distribuzione verificati: " + str(output))
