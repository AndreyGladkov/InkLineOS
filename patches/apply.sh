#!/usr/bin/env bash
set -euo pipefail

usage() {
    echo "usage: $0 [--public] [--dry-run] <lineage tree>" >&2
    exit 2
}

public=0
dry_run=0
while [[ $# -gt 1 ]]; do
    case $1 in
        --public) public=1 ;;
        --dry-run) dry_run=1 ;;
        *) usage ;;
    esac
    shift
done
[[ $# -eq 1 ]] || usage

tree=$(cd "$1" && pwd)
patches=$(cd "$(dirname "$0")" && pwd)

# The public image keeps the stock LineageOS fonts: Golos Text goes only into the author's own build.
golos_patches=(
    'frameworks_base/0012-*'
    'external_roboto-fonts/*'
    'external_google-fonts_google-sans-flex/*'
    'packages_overlays_Lineage/*'
)

is_golos() {
    local pattern
    for pattern in "${golos_patches[@]}"; do
        [[ $1 == $pattern ]] && return 0
    done
    return 1
}

declare -A project_by_dir
while read -r project; do
    project_by_dir[${project//\//_}]=$project
done < <(cd "$tree" && repo list -p)

for dir in "$patches"/*/; do
    name=$(basename "$dir")
    project=${project_by_dir[$name]:-}
    if [[ -z $project ]]; then
        echo "no project in $tree for $name" >&2
        exit 1
    fi
    for patch in "$dir"*.patch; do
        relative=${patch#"$patches"/}
        if (( public )) && is_golos "$relative"; then
            echo "skip  $relative"
            continue
        fi
        echo "apply $relative -> $project"
        (( dry_run )) || git -C "$tree/$project" am -q --keep-cr "$patch"
    done
done
