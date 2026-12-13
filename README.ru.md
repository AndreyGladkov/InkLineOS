# InkLine OS

[English](README.md) · **Русский**

Образ `system` для Hisense A9 (HLTE556N) на основе LineageOS 23.2 GSI (Android 16) и приложения под его e-ink экран. Вендор и ядро остаются стоковыми: Android 11, сборка L2037, ядро 4.19.

Готовые образы и инструкция по установке — в [релизах A9PatchingService](https://github.com/AndreyGladkov/A9PatchingService/releases/latest).

## Что где лежит

| Папка | Что внутри |
|---|---|
| `apps/inklineos-settings` | InkLine OS Settings: офлайн-режим, пауза листания, полоска навигации, подсветка, уведомления, экран блокировки |
| `apps/ink` | Ink-приложения (сабмодуль): лаунчер, телефон, сообщения, часы и другие |
| `lineage/` | Основа дерева: манифесты, чужие патчи, которые нужны A9, и скрипт наложения серии HBPC |
| `patches/` | Наши патчи к исходникам LineageOS и `apply.sh` |
| `devices/hisense-a9/prep.sh` | Подготовка собранного `system.img`: патчер с Ink-приложениями и без них, сжатие, `adb_keys` для своего телефона |

Патчер готового образа (smali-правки `services.jar` и SystemUI, `build.prop`, установка приложений, IMS, root-демон A9 Service) лежит в [A9PatchingService](https://github.com/AndreyGladkov/A9PatchingService), в `app/external_scripts/system_img_patcher`.

## Слои изменений

Патчи накладываются по порядку, каждый слой на предыдущий:

1. **LineageOS 23.2** — ревизия манифеста в `lineage/sync.sh`.
2. **TrebleDroid и MisterZtr** — серия патчей из [LineageOS_gsi_HBPC](https://github.com/dianqk/LineageOS_gsi_HBPC) на коммите `c1b0751`, папки `patches/trebledroid`, `trebledroid-staging` и `personal`.
3. **Восстановленные патчи MisterZtr** — `lineage/upstream/restored-upstream`, 75 патчей. В форке HBPC их нет, а старому вендору A9 они нужны. Список — в `list.txt`.
4. **VNDK 28–30 и linkerconfig** — `lineage/upstream/packages_modules_vndk`, `system_linkerconfig` и `device_phh_treble/base-vndk30.diff`. Без них не грузится вендор Android 11.
5. **E-ink интерфейс HBPC** — `lineage/apply-hbpc-a9.py` накладывает 52 из 77 патчей серии `hbpc/patches/hibreak`. Функции, которые нужны только Bigme HiBreak, пропускаются, список — `SKIPPED_FEATURES` в скрипте.
6. **Наши патчи** — `patches/`, по папке на проект. Имя папки — путь проекта, где `/` заменён на `_`.

## Сборка с нуля

Порядок восстановлен по истории дерева в VM. Полная сборка с нуля по этому репозиторию ещё не проверялась.

```sh
# Синхронизация: sync.sh делает repo init и кладёт hibreak.xml из HBPC (копия — lineage/manifests),
# a9.xml с prebuilts/vndk положить в .repo/local_manifests рядом до repo sync; пути заданы в скрипте
bash lineage/sync.sh

# Слои 2–3: клон LineageOS_gsi_HBPC на c1b0751 в корне дерева, затем
bash LineageOS_gsi/patches/apply-patches.sh
# и те же шаги apply_patch_dir для lineage/upstream/restored-upstream

# Слой 4: git am из lineage/upstream/packages_modules_vndk и system_linkerconfig,
# git apply lineage/upstream/device_phh_treble/base-vndk30.diff в device/phh/treble

# Слой 5: пути HBPC и дерева заданы в начале скрипта
python3 lineage/apply-hbpc-a9.py

# Слой 6
patches/apply.sh <дерево>            # своя сборка, системный шрифт Golos Text
patches/apply.sh --public <дерево>   # публичный образ, стоковые шрифты LineageOS
patches/apply.sh --dry-run <дерево>  # показать, что куда ляжет

# Сборка
source build/envsetup.sh
breakfast lineage_arm64_bgN4-bp4a-userdebug
make systemimage

# Подготовка образа, пути к рабочей папке и патчеру заданы в начале скрипта
bash devices/hisense-a9/prep.sh
```

`prep.sh` делает три образа: `public.img` с Ink-приложениями, `public-no-ink.img` со стоковыми приложениями LineageOS (из Ink остаются InkLine OS Settings и Ink Keyboard) и `own.img`. В `own.img` добавлен `adb_keys` этого Mac.

Ключей в репозитории нет. `make` подписывает образ своими ключами из `vendor/lineage-priv/keys`. Патчеру нужен ключ платформы (`platform.pk8` и `platform.x509.pem`), которым подписан `framework-res.apk` образа: иначе SystemUI, TrebleApp и InkLine OS Settings не получат привилегий платформы.

## Новый патч

Правки в дереве коммитить в проекте и выгружать в `patches/<проект>/` следующим номером:

```sh
git -C <дерево>/frameworks/base format-patch --zero-commit --binary --start-number 18 -1 HEAD -o patches/frameworks_base
```

Патчи к одному проекту зависят от предыдущих номеров. Патчи SettingsLib в `frameworks_base` нужны патчу `packages_apps_Settings/0004`.
