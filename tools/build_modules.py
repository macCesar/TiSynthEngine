"""Build both module packages with the SDK selected in the iOS project."""
import json
from pathlib import Path
import re
import subprocess
import sys

ROOT = Path(__file__).resolve().parents[1]


def main():
    config = (ROOT / 'ios/titanium.xcconfig').read_text()
    version = re.search(r'^TITANIUM_SDK_VERSION\s*=\s*(\S+)', config, re.M)
    if not version:
        sys.exit('Set TITANIUM_SDK_VERSION in ios/titanium.xcconfig.')
    sdk = version.group(1)
    inventory = subprocess.check_output(['ti', 'sdk', 'list', '--json', '--no-banner'], cwd=ROOT)
    sdk_path = json.loads(inventory)['installed'].get(sdk)
    if not sdk_path:
        sys.exit(f'Titanium SDK {sdk} is not installed. Check ios/titanium.xcconfig.')
    for platform in ('ios', 'android'):
        subprocess.run(['ti', 'build', '-p', platform, '--sdk', sdk, '--build-only', '--no-prompt'],
                       cwd=ROOT / platform, check=True)
    subprocess.run([sys.executable, 'tools/package_documentation.py', '--sdk-path', sdk_path],
                   cwd=ROOT, check=True)


if __name__ == '__main__':
    main()
