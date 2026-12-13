# /// script
# requires-python = ">=3.10"
# dependencies = ["uiautomator2==3.11.1"]
# ///
import argparse
import re
from time import monotonic, sleep
from xml.etree import ElementTree

import uiautomator2 as u2


PACKAGE = "com.vivaladaniel.ydhome"
MAIN = "dev.omalauncher.MainActivity"
CODEX = "dev.omalauncher.CodexWindow"
RESUMED_CODEX = re.compile(r"ResumedActivity[^\n]*dev\.omalauncher\.CodexWindow t(\d+)")
RETURN_LABELS = "back to launcher|вернуться в лаунчер|повернутися до лаунчера"
CLOSE_LABELS = "close terminal session|закрыть сеанс терминала|закрити сеанс термінала"


def wait_for(predicate, failure, timeout=8):
    deadline = monotonic() + timeout
    while monotonic() < deadline:
        if result := predicate():
            return result
        sleep(0.25)
    raise AssertionError(failure)


def expect_activity(device, name):
    def active():
        current = device.app_current()
        return current["package"] == PACKAGE and current["activity"].endswith(name)

    wait_for(active, f"Expected {name} in the foreground")


def codex_task(device):
    output = device.shell("dumpsys activity activities").output
    if match := RESUMED_CODEX.search(output):
        return match.group(1)


def keyboard_shown(device):
    output = device.shell("dumpsys input_method").output
    return "mInputShown=true" in output and "mServedView=dev.omalauncher.ui.KeyboardSink" in output


def tap(device, label, *, attribute="content-desc", package=PACKAGE):
    pattern = re.compile(label)

    def locate():
        tree = ElementTree.fromstring(device.dump_hierarchy())
        matches = []
        for node in tree.iter("node"):
            if package and node.get("package") != package:
                continue
            if pattern.fullmatch(node.get(attribute, "")):
                left, top, right, bottom = map(int, re.findall(r"\d+", node.attrib["bounds"]))
                matches.append(((right - left) * (bottom - top), (left + right) // 2, (top + bottom) // 2))
        return max(matches, default=None)

    _, x, y = wait_for(locate, f"Could not find Android UI element {label}")
    device.click(x, y)


def resume_from_recents(device, recents_card, task):
    device.press("recent")
    tap(device, recents_card, package=None)
    expect_activity(device, CODEX)
    wait_for(lambda: codex_task(device) == task, "Recents opened a different Codex session")


def open_keyboard(device):
    if not keyboard_shown(device):
        tap(device, "⌨", attribute="text")
    wait_for(lambda: keyboard_shown(device), "Codex's terminal input did not attach to Android's keyboard")


def run(device, recents_card):
    device.app_start(PACKAGE, MAIN)
    expect_activity(device, MAIN)
    tap(device, "Codex")
    expect_activity(device, CODEX)
    task = wait_for(lambda: codex_task(device), "Codex task ID unavailable")
    open_keyboard(device)

    device.press("home")
    resume_from_recents(device, recents_card, task)
    open_keyboard(device)
    device.press("back")
    wait_for(lambda: not keyboard_shown(device), "Android Back failed to hide the keyboard")
    expect_activity(device, CODEX)
    device.press("back")
    expect_activity(device, MAIN)
    print("Passed: Home, Recents, keyboard focus, and Android Back")

    resume_from_recents(device, recents_card, task)
    tap(device, RETURN_LABELS)
    expect_activity(device, MAIN)
    resume_from_recents(device, recents_card, task)
    tap(device, CLOSE_LABELS)
    expect_activity(device, MAIN)
    recent = device.shell("dumpsys activity recents").output
    assert not re.search(rf"\bTask\{{[^\n]*#{task}\b", recent), "Closed Codex session is still in Recents"
    print("Passed: launcher button preserves the session and close removes its task")


def main():
    parser = argparse.ArgumentParser(description="Exercise Codex navigation on a device with Y&D Home, Arch and the Codex shortcut already configured.")
    parser.add_argument("--serial", required=True, help="Android device serial from adb devices")
    parser.add_argument("--recents-card", default=r"Y&D Home Codex,.*", help="Regex for the Android Recents card content description")
    args = parser.parse_args()
    run(u2.connect(args.serial), args.recents_card)


if __name__ == "__main__":
    main()
