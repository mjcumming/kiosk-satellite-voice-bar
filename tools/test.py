#!/usr/bin/env python3
"""Check the manifest's choices against the code, then run the plugin against a pretend host."""
import json, os, subprocess, sys, tempfile
from pathlib import Path
sys.path.insert(0, str(Path(__file__).resolve().parent))
from android_sdk import android_platform

root = Path(__file__).resolve().parents[1]
manifest = json.loads((root / 'kiosk-satellite-plugin.json').read_text())
code = '\n'.join(p.read_text() for p in (root / 'src').rglob('*.java'))
for s in manifest['settings']:
    if f'"{s["key"]}"' not in code:
        raise SystemExit(f'No code reads the setting {s["key"]}')
    if s['type'] == 'select' and f'"{s["default"]}"' not in code:
        raise SystemExit(f'The default of {s["key"]} is not in the code: {s["default"]}')
java = os.environ.get('JAVA_HOME')
tool = lambda name: str(Path(java) / 'bin' / name) if java else name
platform = str(android_platform(Path(os.environ.get('ANDROID_HOME', os.environ.get('ANDROID_SDK_ROOT', str(Path.home() / 'android-sdk'))))))
sources = [str(p) for d in ('sdk/src', 'src', 'tests') for p in sorted((root / d).rglob('*.java'))]
with tempfile.TemporaryDirectory(prefix='voice-bar-test-') as out:
    subprocess.run([tool('javac'), '-nowarn', '-encoding', 'UTF-8', '--release', '8', '-cp', platform, '-d', out, *sources], check=True)
    subprocess.run([tool('java'), '-ea', '-cp', os.pathsep.join([out, platform]), 'io.github.mjcumming.voicebar.VoiceBarTest'], check=True, cwd=root)
