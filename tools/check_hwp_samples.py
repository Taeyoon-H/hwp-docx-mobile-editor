"""Fetch pinned compatibility samples into a temporary directory and check the Java engine."""
import hashlib
import os
from pathlib import Path
import subprocess
import tempfile
import urllib.request

ROOT = Path(__file__).resolve().parents[1]
BASE = "https://raw.githubusercontent.com/edwardkim/rhwp/981ce66b4183b13c1a3b5907e04a8969c8c42034/fuzz/corpus/"
SAMPLES = [
    ("parse_hwp3/hwp3-sample.hwp", "645525c8cd5ec11b1742ba7cfc759f68622861916233b5e982385cdb12f0ced2", "HWP3", 0),
    ("parse_hwp/english.hwp", "ee72c16067013e110528375f04b2d123a8c4b0eaa9fee35fb39983614791e7e9", "HWP", 47),
    ("parse_hwp/-2024.hwp", "cedec7a479b01937abefffa835bda69826f8f4d01a3628f6efef75baab7c4cf1", "HWP", 2),
    ("parse_hwpx/-2024.hwpx", "a762e165576050cf491cca6b00c941db97cd6730e3a8a34944a7cc15e72e1012", "HWPX", 4),
]


def java_tool(name):
    return str(Path(os.environ["JAVA_HOME"]) / "bin" / name) if "JAVA_HOME" in os.environ else name


def main():
    core = ROOT / "app/src/main/java/io/github/haetae8554/mobileeditor/core"
    with tempfile.TemporaryDirectory() as directory:
        work = Path(directory)
        subprocess.run([java_tool("javac"), "-encoding", "UTF-8", "-d", work,
                        *sorted(core.glob("*.java")), ROOT / "tools/HwpCompatibility.java"], check=True)
        for source, digest, expected_format, blocks in SAMPLES:
            with urllib.request.urlopen(BASE + source, timeout=30) as response:
                data = response.read(1024 * 1024)
            if hashlib.sha256(data).hexdigest() != digest:
                raise ValueError(f"Unexpected sample digest for {source}")
            sample = work / Path(source).name
            sample.write_bytes(data)
            subprocess.run([java_tool("java"), "-cp", work, "HwpCompatibility", sample,
                            expected_format, str(blocks)], check=True)


if __name__ == "__main__":
    main()
