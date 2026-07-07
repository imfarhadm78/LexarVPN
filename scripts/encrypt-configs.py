#!/usr/bin/env python3
"""
Encrypts WireGuard/AmneziaWG config files using AES-256-GCM.
Compatible with the Kotlin/Java NativeCrypto.encryptConfig() format.

Format: salt(16) + iv(12) + ciphertext (includes GCM tag)

Usage:
    python encrypt-configs.py --password YOUR_PASSWORD

Or set environment variable:
    export CONFIG_ENCRYPTION_PASSWORD=YOUR_PASSWORD
    python encrypt-configs.py
"""

import os
import sys
import json
import hashlib
from pathlib import Path

try:
    from cryptography.hazmat.primitives.ciphers.aead import AESGCM
    from cryptography.hazmat.primitives.kdf.pbkdf2 import PBKDF2HMAC
    from cryptography.hazmat.primitives import hashes
    HAS_CRYPTOGRAPHY = True
except ImportError:
    HAS_CRYPTOGRAPHY = False

# Configuration
PROJECT_ROOT = Path(__file__).parent.parent
CONFIGS_DIR = PROJECT_ROOT
OUTPUT_DIR = PROJECT_ROOT / "app" / "src" / "main" / "assets" / "configs"

# Config files to encrypt
CONFIG_FILES = [
    {
        "filename": "Configwireguard2026-7-7_1-01.conf",
        "name": "Lexar Server 1",
        "engine": "WIREGUARD"
    },
    {
        "filename": "Configwireguard2026-7-7_1-01 (1).conf",
        "name": "Lexar Server 2",
        "engine": "AMNEZIAWG"
    }
]

# Crypto parameters (must match Kotlin NativeCrypto)
SALT_SIZE = 16      # 16 bytes salt
IV_SIZE = 12        # 12 bytes IV (GCM standard)
KEY_SIZE = 32       # 256 bits
KDF_ITERATIONS = 100_000


def derive_key(password: str, salt: bytes) -> bytes:
    """Derive AES-256 key from password using PBKDF2."""
    if HAS_CRYPTOGRAPHY:
        kdf = PBKDF2HMAC(
            algorithm=hashes.SHA256(),
            length=KEY_SIZE,
            salt=salt,
            iterations=KDF_ITERATIONS,
        )
        return kdf.derive(password.encode('utf-8'))
    else:
        raise RuntimeError(
            "cryptography library not installed. "
            "Install with: pip install cryptography"
        )


def encrypt_data(plaintext: bytes, password: str) -> bytes:
    """
    Encrypt data using AES-256-GCM.
    Format: salt(16) + iv(12) + ciphertext (includes GCM tag)
    """
    if not HAS_CRYPTOGRAPHY:
        raise RuntimeError("cryptography library required")

    salt = os.urandom(SALT_SIZE)
    iv = os.urandom(IV_SIZE)
    key = derive_key(password, salt)

    # AESGCM.encrypt returns ciphertext + tag (16 bytes)
    aesgcm = AESGCM(key)
    ciphertext_with_tag = aesgcm.encrypt(iv, plaintext, None)

    # Combine: salt + iv + ciphertext_with_tag
    return salt + iv + ciphertext_with_tag


def encrypt_configs(password: str):
    """Encrypt all config files and save to assets directory."""
    # Create output directory
    OUTPUT_DIR.mkdir(parents=True, exist_ok=True)

    configs_metadata = []

    for config_info in CONFIG_FILES:
        input_file = CONFIGS_DIR / config_info["filename"]

        if not input_file.exists():
            print(f"Warning: {input_file} not found, skipping...")
            continue

        print(f"Encrypting: {config_info['filename']}")

        # Read config content
        with open(input_file, 'r', encoding='utf-8') as f:
            config_content = f.read()

        # Encrypt
        encrypted_data = encrypt_data(config_content.encode('utf-8'), password)

        # Output filename (remove extension, add .enc)
        output_name = config_info["filename"].replace('.conf', '.enc')
        output_file = OUTPUT_DIR / output_name

        # Save encrypted file
        with open(output_file, 'wb') as f:
            f.write(encrypted_data)

        print(f"  -> Saved: {output_file}")

        # Add to metadata
        configs_metadata.append({
            "name": config_info["name"],
            "engine": config_info["engine"],
            "encryptedFile": output_name
        })

    # Save metadata JSON
    metadata_file = OUTPUT_DIR / "configs.json"
    with open(metadata_file, 'w', encoding='utf-8') as f:
        json.dump(configs_metadata, f, indent=2)

    print(f"\nMetadata saved: {metadata_file}")
    print(f"Total configs encrypted: {len(configs_metadata)}")
    print("\nDone! Configs are ready to be embedded in the APK.")


def main():
    # Get password from argument or environment
    password = None

    if len(sys.argv) > 1 and sys.argv[1] == '--password':
        if len(sys.argv) > 2:
            password = sys.argv[2]
    elif len(sys.argv) > 1:
        password = sys.argv[1]

    if not password:
        password = os.environ.get('CONFIG_ENCRYPTION_PASSWORD')

    if not password:
        print("Error: Password required!")
        print("\nUsage:")
        print("  python encrypt-configs.py --password YOUR_PASSWORD")
        print("  python encrypt-configs.py YOUR_PASSWORD")
        print("  export CONFIG_ENCRYPTION_PASSWORD=YOUR_PASSWORD && python encrypt-configs.py")
        sys.exit(1)

    print("=" * 60)
    print("LexarVPN Config Encryption")
    print("=" * 60)
    print(f"Project root: {PROJECT_ROOT}")
    print(f"Output directory: {OUTPUT_DIR}")
    print()

    encrypt_configs(password)


if __name__ == '__main__':
    main()
