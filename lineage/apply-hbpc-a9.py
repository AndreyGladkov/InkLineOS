import json
import subprocess
import sys
from pathlib import Path

HBPC = Path('/work/LineageOS_gsi/hbpc')
TREE = Path.home() / 'lineage-23.2'
STATE = Path('/work/a9-patches/hbpc-a9')

SKIPPED_FEATURES = {
    'hardware-keys', 'wwan-service-reconnect-refresh', 'wwan-oos-radio-recovery',
    'hibreak-only-packages', 'xrz-anti-ghosting', 'eink-gc16-clear', 'eink-sleep-screen',
    'eink-no-color-fade', 'eink-composition-damage', 'eink-touch-scroll',
    'eink-ime-layer-flag', 'ext4-only-products', 'mtk-volte', 'nr-off-on-wifi',
    'treble-ims-settings',
}
SKIPPED_BASELINE_PROJECTS = {'system/sepolicy', 'frameworks/native', 'vendor/a9_services'}


def git(project, *args, check=True):
    return subprocess.run(['git', '-C', str(project), *args], check=check,
                          capture_output=True, text=True)


def selected(series):
    for entry in series:
        if entry['feature'] in SKIPPED_FEATURES:
            continue
        if entry['feature'] == 'hibreak-baseline' and entry['project'] in SKIPPED_BASELINE_PROJECTS:
            continue
        yield entry


def main():
    series = json.loads((HBPC / 'patches/hibreak/series.json').read_text())
    entries = list(selected(series))
    STATE.mkdir(parents=True, exist_ok=True)
    heads_file = STATE / 'heads-before.txt'
    if not heads_file.exists():
        heads = {e['project']: git(TREE / e['project'], 'rev-parse', 'HEAD').stdout.strip()
                 for e in entries}
        heads_file.write_text(''.join(f'{p} {h}\n' for p, h in sorted(heads.items())))
    failed_projects = set()
    for entry in entries:
        project = TREE / entry['project']
        patch = HBPC / entry['patch']
        label = f"{entry['feature']:32} {entry['project']:32} {patch.name}"
        if entry['project'] in failed_projects:
            print(f'SKIP  {label} (earlier patch failed)')
            continue
        result = git(project, 'am', '-3', '--keep-cr', str(patch), check=False)
        if result.returncode == 0:
            print(f'OK    {label}')
            continue
        print(f'FAIL  {label}\n' + (result.stdout + result.stderr).strip()[-1500:])
        git(project, 'am', '--abort', check=False)
        failed_projects.add(entry['project'])
    print(f'selected {len(entries)} of {len(series)}; failed projects: {sorted(failed_projects)}')
    sys.exit(1 if failed_projects else 0)


main()
