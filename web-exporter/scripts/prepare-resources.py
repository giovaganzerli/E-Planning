"""Rebuild vendored files; no credentials, deployment or application API access."""
from pathlib import Path
import base64
import hashlib
import io
import tarfile
import urllib.request

folder = Path(__file__).resolve().parent.parent
version = "1.4.4"
expected = "sha512-T6VRRpF3+czIGcXW/LOeoD7Ej28d8CF1UMEAbJyJRUtYMvyXAgxUPW2kbUibumvV9LiUQAznJOFyeYclzSJMMg=="
data = urllib.request.urlopen(f"https://registry.npmjs.org/node-forge/-/node-forge-{version}.tgz", timeout=30).read()
actual = "sha512-" + base64.b64encode(hashlib.sha512(data).digest()).decode()
if actual != expected:
    raise RuntimeError("Package integrity mismatch")
with tarfile.open(fileobj=io.BytesIO(data), mode="r:gz") as archive:
    bundle = archive.extractfile("package/dist/forge.min.js").read().decode()
    license_text = archive.extractfile("package/LICENSE").read().decode()
bundle = bundle.split("//# sourceMappingURL=")[0]
wrapper = """// Generated: node-forge VERSION, vendored locally; see THIRD_PARTY_LICENSE.txt.
var EXPORT_FORGE_CACHE_;
function eplanningForge_() {
  if (EXPORT_FORGE_CACHE_) return EXPORT_FORGE_CACHE_;
  var window = {}, navigator = {userAgent:"AppsScriptV8"}, module = {exports:{}}, exports = module.exports;
BUNDLE
  EXPORT_FORGE_CACHE_ = module.exports;
  return EXPORT_FORGE_CACHE_;
}
"""
(folder / "src" / "Forge.gs").write_text(wrapper.replace("VERSION", version).replace("BUNDLE", bundle))
(folder / "THIRD_PARTY_LICENSE.txt").write_text("node-forge " + version + "\n" + license_text)
print("Generated Forge.gs and third-party license; verified pinned package integrity.")
