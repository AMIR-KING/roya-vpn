#!/usr/bin/env python3
"""Build signed split-APK core packs + core-manifest.json for Roya VPN.

Inputs (CI):
  --staging DIR   DIR/<abi>/lib*.so optional cores moved out of the base APK
  --aar DIR       extra extracted AAR native libs, same layout (Proton/URnetwork)
  --out DIR       dist directory receiving pack APKs + core-manifest.json
  --version-name / --version-code / --tag
  --aapt2 / --android-jar / --zipalign / --apksigner
  signing via env STORE_PW / KEY_PW and --ks / --ks-alias
"""
import argparse, hashlib, json, os, subprocess, sys, zipfile
from pathlib import Path

PACKS = {
    "lantern": (["liblantern.so"], ["arm64-v8a"]),
    "geph": (["libgeph.so"], ["arm64-v8a"]),
    "aether": (["libaether.so"], ["arm64-v8a"]),
    "urnetwork": (["liburnetwork.so"], ["arm64-v8a", "armeabi-v7a", "x86_64"]),
    "proton": (["libandroidvpnrust.so", "libspake2.so"], ["arm64-v8a", "armeabi-v7a", "x86", "x86_64"]),
    "tor": (["libtor.so", "libobfs4proxy.so", "libsnowflake.so", "libconjure.so"], ["arm64-v8a", "armeabi-v7a", "x86", "x86_64"]),
    "openconnect": (["libopenconnect.so"], ["arm64-v8a", "armeabi-v7a", "x86", "x86_64"]),
    "snispoof": (["libsnispoof.so"], ["arm64-v8a", "armeabi-v7a", "x86", "x86_64"]),
    "zedscan": (["libzedscan.so", "libzedscan_cli.so"], ["arm64-v8a", "armeabi-v7a", "x86", "x86_64"]),
    "zeptun": (["libzeptun-jni.so"], ["arm64-v8a", "armeabi-v7a", "x86", "x86_64"]),
}

def run(*cmd, env=None):
    print("+", " ".join(cmd), flush=True)
    subprocess.run(cmd, check=True, env=env)

def sha256(path: Path) -> str:
    h = hashlib.sha256()
    with path.open("rb") as f:
        for chunk in iter(lambda: f.read(1 << 20), b""):
            h.update(chunk)
    return h.hexdigest()

def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("--staging", required=True)
    ap.add_argument("--aar", default="")
    ap.add_argument("--out", required=True)
    ap.add_argument("--version-name", required=True)
    ap.add_argument("--version-code", required=True)
    ap.add_argument("--tag", required=True)
    ap.add_argument("--aapt2", required=True)
    ap.add_argument("--android-jar", required=True)
    ap.add_argument("--zipalign", required=True)
    ap.add_argument("--apksigner", required=True)
    ap.add_argument("--ks", required=True)
    ap.add_argument("--ks-alias", required=True)
    a = ap.parse_args()

    staging = Path(a.staging); aar = Path(a.aar) if a.aar else None
    out = Path(a.out); out.mkdir(parents=True, exist_ok=True)
    work = out / "_packwork"; work.mkdir(exist_ok=True)

    def find(abi, lib):
        for root in [staging, aar]:
            if root is None: continue
            p = root / abi / lib
            if p.is_file() and p.stat().st_size > 0:
                return p
        return None

    entries = []
    for pack_id, (libs, abis) in PACKS.items():
        for abi in abis:
            found = [(lib, find(abi, lib)) for lib in libs]
            missing = [lib for lib, p in found if p is None]
            if missing:
                print(f"SKIP {pack_id}/{abi}: missing {missing}", flush=True)
                continue
            split = f"core_{pack_id}"
            manifest = work / f"{pack_id}-{abi}-AndroidManifest.xml"
            manifest.write_text(f'''<?xml version="1.0" encoding="utf-8"?>
<manifest xmlns:android="http://schemas.android.com/apk/res/android"
    package="com.royavpn.android"
    android:versionCode="{a.version_code}"
    android:versionName="{a.version_name}"
    split="{split}"
    android:isFeatureSplit="true">
    <uses-sdk android:minSdkVersion="25" android:targetSdkVersion="36" />
    <application android:hasCode="false" android:extractNativeLibs="true" />
</manifest>
''')
            unsigned = work / f"{pack_id}-{abi}-unsigned.apk"
            run(a.aapt2, "link", "-I", a.android_jar, "--manifest", str(manifest),
                "-o", str(unsigned), "--min-sdk-version", "25", "--target-sdk-version", "36")
            with zipfile.ZipFile(unsigned, "a", zipfile.ZIP_DEFLATED) as z:
                for lib, p in found:
                    z.write(p, f"lib/{abi}/{lib}")
            aligned = work / f"{pack_id}-{abi}-aligned.apk"
            run(a.zipalign, "-f", "-P", "16", "4", str(unsigned), str(aligned))
            name = f"RoyaCore-{pack_id}-{abi}.apk"
            dest = out / name
            env = dict(os.environ)
            run(a.apksigner, "sign", "--ks", a.ks, "--ks-key-alias", a.ks_alias,
                "--ks-pass", "env:STORE_PW", "--key-pass", "env:KEY_PW",
                "--v1-signing-enabled", "false", "--v2-signing-enabled", "true",
                "--v3-signing-enabled", "true", "--v4-signing-enabled", "false",
                "--out", str(dest), str(aligned), env=env)
            url = f"https://github.com/AMIR-KING/roya-vpn/releases/download/{a.tag}/{name}"
            entries.append({
                "id": pack_id, "abi": abi, "split": split,
                "version": a.version_name, "versionCode": int(a.version_code),
                "file": name, "sizeBytes": dest.stat().st_size,
                "sha256": sha256(dest), "libs": libs,
                "urls": [url],
            })
            print(f"PACK {name} {dest.stat().st_size} bytes", flush=True)

    if not entries:
        print("no core packs built", file=sys.stderr); return 1
    manifest = {
        "packageName": "com.royavpn.android",
        "versionName": a.version_name,
        "versionCode": int(a.version_code),
        "essential": ["sing-box", "xray", "wireguard"],
        "packs": entries,
    }
    (out / "core-manifest.json").write_text(json.dumps(manifest, indent=2) + "\n")
    print(f"core-manifest.json: {len(entries)} packs")
    return 0

if __name__ == "__main__":
    raise SystemExit(main())
