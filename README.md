# InkLine OS

**English** · [Русский](README.ru.md)

A `system` image for the Hisense A9 (HLTE556N) built on the LineageOS 23.2 GSI (Android 16), with apps made for its e-ink screen. The vendor and kernel stay stock: Android 11, build L2037, kernel 4.19.

Ready images and installation steps are in the [A9PatchingService releases](https://github.com/AndreyGladkov/A9PatchingService/releases/latest).

## Repository layout

| Folder | Contents |
|---|---|
| `apps/inklineos-settings` | InkLine OS Settings: offline mode, scroll pause, navigation handle, backlight, notifications, lock screen |
| `apps/ink` | The Ink apps (submodule): launcher, phone, messages, clock and more |
| `lineage/` | The base of the tree: manifests, third-party patches the A9 needs, and the script that applies the HBPC series |
| `patches/` | Our patches to the LineageOS sources and `apply.sh` |
| `devices/hisense-a9/prep.sh` | Prepares the built `system.img`: the patcher with and without the Ink apps, compression, `adb_keys` for your own phone |

The patcher for the finished image (smali changes to `services.jar` and SystemUI, `build.prop`, app installation, IMS, the A9 Service root daemon) lives in [A9PatchingService](https://github.com/AndreyGladkov/A9PatchingService), under `app/external_scripts/system_img_patcher`.

## Layers of changes

Patches are applied in order, each layer on top of the previous one:

1. **LineageOS 23.2**: the manifest revision in `lineage/sync.sh`.
2. **TrebleDroid and MisterZtr**: the patch series from [LineageOS_gsi_HBPC](https://github.com/dianqk/LineageOS_gsi_HBPC) at commit `c1b0751`, folders `patches/trebledroid`, `trebledroid-staging` and `personal`.
3. **Restored MisterZtr patches**: `lineage/upstream/restored-upstream`, 75 patches. The HBPC fork dropped them, but the old A9 vendor needs them. The list is in `list.txt`.
4. **VNDK 28–30 and linkerconfig**: `lineage/upstream/packages_modules_vndk`, `system_linkerconfig` and `device_phh_treble/base-vndk30.diff`. Without them the Android 11 vendor does not boot.
5. **HBPC e-ink interface**: `lineage/apply-hbpc-a9.py` applies 52 of the 77 patches of the `hbpc/patches/hibreak` series. Features only the Bigme HiBreak needs are skipped; the list is `SKIPPED_FEATURES` in the script.
6. **Our patches**: `patches/`, one folder per project. The folder name is the project path with `/` replaced by `_`.

## Building from scratch

The order was reconstructed from the history of the tree in the VM. A full build from scratch following this repository has not been tested yet.

```sh
# Sync: sync.sh runs repo init and puts hibreak.xml from HBPC (a copy is in lineage/manifests);
# put a9.xml with prebuilts/vndk next to it in .repo/local_manifests before repo sync; paths are set in the script
bash lineage/sync.sh

# Layers 2–3: clone LineageOS_gsi_HBPC at c1b0751 into the root of the tree, then
bash LineageOS_gsi/patches/apply-patches.sh
# and the same apply_patch_dir steps for lineage/upstream/restored-upstream

# Layer 4: git am from lineage/upstream/packages_modules_vndk and system_linkerconfig,
# git apply lineage/upstream/device_phh_treble/base-vndk30.diff in device/phh/treble

# Layer 5: the HBPC and tree paths are set at the top of the script
python3 lineage/apply-hbpc-a9.py

# Layer 6
patches/apply.sh <tree>            # own build, Golos Text as the system font
patches/apply.sh --public <tree>   # public image, stock LineageOS fonts
patches/apply.sh --dry-run <tree>  # show what goes where

# Build
source build/envsetup.sh
breakfast lineage_arm64_bgN4-bp4a-userdebug
make systemimage

# Prepare the image; the work folder and patcher paths are set at the top of the script
bash devices/hisense-a9/prep.sh
```

`prep.sh` makes three images: `public.img` with the Ink apps, `public-no-ink.img` with the stock LineageOS apps (of the Ink ones, InkLine OS Settings and Ink Keyboard stay) and `own.img`, which adds the `adb_keys` of this Mac.

There are no keys in the repository. `make` signs the image with your own keys from `vendor/lineage-priv/keys`. The patcher needs the platform key (`platform.pk8` and `platform.x509.pem`) that signed the image's `framework-res.apk`: otherwise SystemUI, TrebleApp and InkLine OS Settings do not get platform privileges.

## A new patch

Commit changes in the tree inside their project and export them to `patches/<project>/` with the next number:

```sh
git -C <tree>/frameworks/base format-patch --zero-commit --binary --start-number 18 -1 HEAD -o patches/frameworks_base
```

Patches to one project depend on the earlier numbers. The SettingsLib patches in `frameworks_base` are needed by `packages_apps_Settings/0004`.
