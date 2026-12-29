"""Check repository-supplied build inputs before invoking the Gradle wrapper."""
from hashlib import sha256
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
FILES = {
    "app/libs/libxposed-api-102.0.0.jar":
        "a515dd7a53cd7a47c05e101dff77d61acb3091a97b20a885b9ea3494412db985",
    "gradle/wrapper/gradle-wrapper.jar":
        "2db75c40782f5e8ba1fc278a5574bab070adccb2d21ca5a6e5ed840888448046",
}
DISTRIBUTION = "f397b287023acdba1e9f6fc5ea72d22dd63669d59ed4a289a29b1a76eee151c6"


def main():
    for name, expected in FILES.items():
        if sha256((ROOT / name).read_bytes()).hexdigest() != expected:
            raise SystemExit(f"Unexpected SHA-256 for {name}")
        print(f"PASS {name}")

    properties = ROOT / "gradle/wrapper/gradle-wrapper.properties"
    lines = properties.read_text(encoding="ascii").splitlines()
    for key, value in {
        "distributionUrl": r"https\://services.gradle.org/distributions/gradle-8.11.1-bin.zip",
        "distributionSha256Sum": DISTRIBUTION,
    }.items():
        entries = [line for line in lines if line.strip().startswith(key)]
        if entries != [f"{key}={value}"]:
            raise SystemExit(f"Unexpected Gradle wrapper setting {key}")
    if not (ROOT / "gradle/verification-metadata.xml").is_file():
        raise SystemExit("Missing Gradle dependency checksums")
    print("PASS Gradle distribution URL and checksum pin")


if __name__ == "__main__":
    main()
