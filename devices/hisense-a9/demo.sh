#!/usr/bin/env bash
# Puts the A9 into the same state before every take and records it.
#   demo.sh on [HH:MM]     clean status bar, Do Not Disturb, long screen timeout
#   demo.sh clock HH:MM    another time in the status bar
#   demo.sh off            everything back as it was before "on"
#   demo.sh check          what is still to be done by hand
#   demo.sh rec NAME [S]   screen recording of S seconds (180 at most) into $TAKES/NAME.mp4
#   demo.sh shot NAME      screenshot into $TAKES/NAME.png
#   demo.sh notify         made-up notifications: messages, mail, delivery, calendar, a task
#   demo.sh notify T TEXT  one more notification with the title T
#   demo.sh unnotify       all of them gone again
set -euo pipefail

export ANDROID_SERIAL="${ANDROID_SERIAL:-71c0b8ab}"
TAKES="${TAKES:-$HOME/Movies/inkline-takes}"
SAVED=/data/local/tmp/inkline-demo-saved
A9_SERVICE=com.lmqr.ha9_comp_service

on_device() { adb shell "$@" | tr -d '\r'; }

# adb shell joins its arguments into one line for the device shell, so text with spaces and
# quotes has to be quoted for that shell.
quoted() {
    local arg out=() closed_quote="'\\''"
    for arg in "$@"; do out+=("'${arg//\'/$closed_quote}'"); done
    echo "${out[*]}"
}

require_a9() {
    if ! adb get-state >/dev/null 2>&1; then
        echo "The A9 ($ANDROID_SERIAL) is not connected." >&2
        exit 1
    fi
}

demo() {
    local command=$1
    shift
    on_device am broadcast -a com.android.systemui.demo -e command "$command" "$@" >/dev/null
}

hhmm() {
    [[ $1 =~ ^([01][0-9]|2[0-3]):[0-5][0-9]$ ]] || { echo "Time is HH:MM, got $1" >&2; exit 1; }
    echo "${1/:/}"
}

on() {
    local time
    time=$(hhmm "${1:-09:41}")
    if [ -z "$(on_device "[ -f $SAVED ] && echo saved")" ]; then
        on_device "echo zen_mode=\$(settings get global zen_mode) > $SAVED"
        on_device "echo screen_off_timeout=\$(settings get system screen_off_timeout) >> $SAVED"
        on_device "echo sysui_demo_allowed=\$(settings get global sysui_demo_allowed) >> $SAVED"
    fi
    on_device settings put global sysui_demo_allowed 1
    on_device settings put system screen_off_timeout 600000
    # Alarms only: no heads-up from real apps in the middle of a take.
    on_device cmd notification set_dnd alarms
    demo enter
    demo clock -e hhmm "$time"
    demo battery -e level 100 -e plugged false -e powersave false
    demo network -e wifi show -e level 4 -e fully true -e mobile show -e datatype none -e level 4
    demo status -e volume hide -e bluetooth hide -e location hide -e alarm hide -e zen hide -e mute hide \
        -e speakerphone hide -e tty hide -e eri hide -e sync hide -e managed_profile hide -e cast hide -e hotspot hide
    demo notifications -e visible false
    echo "Demo on: status bar at ${1:-09:41}, Do Not Disturb, screen off after 10 min."
}

off() {
    demo exit
    local saved
    saved=$(on_device "cat $SAVED 2>/dev/null" || true)
    if [ -z "$saved" ]; then
        echo "Nothing saved by \"on\": only the status bar is back."
        return
    fi
    local zen timeout allowed
    zen=$(sed -n 's/^zen_mode=//p' <<<"$saved")
    timeout=$(sed -n 's/^screen_off_timeout=//p' <<<"$saved")
    allowed=$(sed -n 's/^sysui_demo_allowed=//p' <<<"$saved")
    # Settings.Global.ZEN_MODE: 0 off, 1 important interruptions, 2 total silence, 3 alarms.
    case "$zen" in
        1) on_device cmd notification set_dnd priority ;;
        2) on_device cmd notification set_dnd none ;;
        3) on_device cmd notification set_dnd alarms ;;
        *) on_device cmd notification set_dnd off ;;
    esac
    [[ $timeout =~ ^[0-9]+$ ]] && on_device settings put system screen_off_timeout "$timeout"
    if [[ $allowed =~ ^[01]$ ]]; then on_device settings put global sysui_demo_allowed "$allowed"; else on_device settings delete global sysui_demo_allowed >/dev/null; fi
    on_device rm -f "$SAVED"
    echo "Demo off: everything as before."
}

check() {
    echo "Model: $(on_device getprop ro.product.model)"
    [ "$(on_device settings get secure navigation_mode)" = 2 ] && echo "ok   gesture navigation" || echo "TODO gesture navigation: holding the handle needs it"
    on_device pm path "$A9_SERVICE" >/dev/null 2>&1 && echo "ok   A9 Service installed" || echo "TODO A9 Service is missing"
    echo "TODO A9 Service: \"Allow Control via Broadcasts\" on, or the picture is not shown in CLEAR"
    echo "     Notifications now (clear the personal ones):"
    on_device dumpsys notification | sed -n 's/.*NotificationRecord(.*pkg=\([^ ]*\).*/\1/p' | sort | uniq -c | sed 's/^/       /'
    cat <<'EOF'
     By hand in InkLine OS Settings and Ink Launcher:
       - Lock screen: the picture, the clock, "Fade under the clock", "Day today"
       - Offline: off at the start, the schedule filled in for the scene with it
       - Scroll pause: on, an app marked Drifting in Ink Launcher to scroll
       - Holding the navigation handle: on, "Fully after" 300 ms
       - Contacts, messages, notes and tasks: made-up names only
EOF
}

rec() {
    local name=${1:?name of the take} seconds=${2:-180}
    if ! [[ $seconds =~ ^[0-9]+$ ]] || ((seconds < 1 || seconds > 180)); then
        echo "1 to 180 seconds" >&2
        exit 1
    fi
    mkdir -p "$TAKES"
    local remote=/sdcard/inkline-take.mp4
    echo "Recording $name for up to ${seconds}s, Ctrl-C stops it early."
    # screenrecord writes a playable file only when it ends by itself or on SIGINT, and Ctrl-C here
    # reaches the local adb, not it.
    trap 'adb shell pkill -INT screenrecord >/dev/null 2>&1 || true' INT
    adb shell screenrecord --time-limit "$seconds" "$remote" || true
    trap - INT
    while [ -n "$(on_device pidof screenrecord || true)" ]; do sleep 0.5; done
    adb pull "$remote" "$TAKES/$name.mp4" >/dev/null
    on_device rm -f "$remote"
    echo "$TAKES/$name.mp4"
}

# The shell posts these as com.android.shell; with "Notifications only in Ink Launcher" on they
# show in Ink Launcher, not in the shade.
post() {
    local tag=$1 icon=$2
    shift 2
    local text=${*: -1} flags=("${@:1:$#-1}")
    local args
    args="$(quoted "${flags[@]}" "$tag" "$text")"
    # An icon this Android cannot resolve fails the whole post, and the icon is only decoration.
    if ! on_device "cmd notification post -i $(quoted "$icon") $args" >/dev/null 2>&1; then
        on_device "cmd notification post $args" >/dev/null
    fi
}

notify() {
    if [ $# -gt 0 ]; then
        post "demo-$(date +%s)" @android:drawable/ic_popup_reminder -t "${1:?title}" "${2:?text}"
        return
    fi
    post demo-family @android:drawable/stat_notify_chat -S messaging --conversation "Семья" \
        --message "Мама:Ты сегодня к ужину?" --message "Папа:Купи хлеба по дороге" "Семья"
    post demo-mail @android:drawable/sym_action_email -S bigtext -t "Олег Смирнов" \
        "Черновик презентации готов, посмотри до пятницы, пожалуйста"
    post demo-parcel @android:drawable/stat_sys_download_done -t "Посылка ждёт" "В пункте выдачи до 14 декабря"
    post demo-meeting @android:drawable/ic_menu_my_calendar -t "Встреча с Ирой" "Сегодня в 18:30, кофейня на Садовой"
    post demo-task @android:drawable/ic_popup_reminder -t "Задачи" "Позвонить в сервис насчёт велосипеда"
    echo "Posted 5 notifications."
}

unnotify() {
    # A force stop takes all of a package's notifications with it, and the shell has no command to
    # cancel the ones it posted.
    on_device am force-stop com.android.shell
    echo "Demo notifications removed."
}

shot() {
    local name=${1:?name of the screenshot}
    mkdir -p "$TAKES"
    adb exec-out screencap -p >"$TAKES/$name.png"
    echo "$TAKES/$name.png"
}

command=${1:-}
[ -n "$command" ] && shift
case "$command" in
    on | off | check | rec | shot | notify | unnotify) require_a9; "$command" "$@" ;;
    clock) require_a9; demo clock -e hhmm "$(hhmm "${1:?HH:MM}")" ;;
    *) sed -n '2,11s/^# \{0,1\}//p' "$0"; exit 1 ;;
esac
