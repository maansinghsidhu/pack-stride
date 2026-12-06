#!/usr/bin/env bash
set -euo pipefail

APP_ID="io.appfactory.packstride"
mkdir -p maestro-artifacts/buttons maestro-artifacts/i18n maestro-artifacts/raw-tests

echo "Installing Maestro CLI..."
curl -Ls "https://get.maestro.mobile.dev" | bash
export PATH="$HOME/.maestro/bin:$PATH"
maestro --version

APK=$(find app/build/outputs/apk/foss/debug -name "*.apk" | head -n 1)
echo "Installing $APK..."
adb install -r "$APK"

dismiss_system_dialogs() {
  adb shell settings put secure anr_show_background 0 >/dev/null 2>&1 || true
  for _ in 1 2 3; do
    adb shell uiautomator dump /sdcard/sys_ui.xml >/dev/null 2>&1 || return 0
    local coords
    coords=$(adb shell cat /sdcard/sys_ui.xml | python3 -c "
import re, sys, xml.etree.ElementTree as ET
xml_text = sys.stdin.read()
root = ET.fromstring(xml_text)
for target_id in ('android:id/aerr_wait', 'android:id/aerr_close', 'android:id/button1'):
    for node in root.iter('node'):
        rid = node.attrib.get('resource-id', '')
        text = node.attrib.get('text', '')
        if rid == target_id or (rid == 'android:id/aerr_wait') or ('isn\'t responding' in xml_text and text in ('Wait', 'Close app')):
            if rid in ('android:id/aerr_wait', 'android:id/aerr_close') or text in ('Wait', 'Close app'):
                m = re.match(r'\[(\d+),(\d+)\]\[(\d+),(\d+)\]', node.attrib.get('bounds', ''))
                if m:
                    x1, y1, x2, y2 = map(int, m.groups())
                    print((x1 + x2) // 2, (y1 + y2) // 2)
                    sys.exit(0)
sys.exit(1)
" 2>/dev/null || true)
    if [ -n "$coords" ]; then
      local x y
      read -r x y <<< "$coords"
      echo "Dismissing System ANR dialog at ($x, $y)..."
      adb shell input tap "$x" "$y"
      sleep 2
    else
      break
    fi
  done
}

# Unlock & dismiss any boot-time System UI ANR dialog before Maestro runs
adb shell wm dismiss-keyguard >/dev/null 2>&1 || true
sleep 3
dismiss_system_dialogs

# Start background screen recording (max 180s) for PR visual review
adb shell screenrecord --time-limit 180 /sdcard/maestro-run.mp4 &
REC_PID=$!

MAESTRO_EXIT=0
maestro test .maestro/ \
  --format junit \
  --output maestro-artifacts/maestro-report.xml \
  --test-output-dir maestro-artifacts/raw-tests || MAESTRO_EXIT=$?

# Collect all numbered button screenshots wherever Maestro saved them
find . maestro-artifacts/raw-tests "$HOME/.maestro/tests" \
  -type f -name "[0-9][0-9]_*.png" \
  -exec cp -f {} maestro-artifacts/buttons/ \; 2>/dev/null || true
ls -la maestro-artifacts/buttons/ || true

adb exec-out screencap -p > maestro-artifacts/final-screen.png || true
adb shell pkill -2 screenrecord || true
wait "$REC_PID" || true
sleep 2
adb pull /sdcard/maestro-run.mp4 maestro-artifacts/maestro-run.mp4 || true

# 13-Language Real Emulator Screenshot Sweep
LOCALES=(en es pt-BR fr de it ja ko zh-CN hi id tr ar)
I18N_FAIL=0

tap_resource_id() {
  local res_id="$1"
  adb shell uiautomator dump /sdcard/ui.xml >/dev/null 2>&1 || return 1
  local coords
  coords=$(adb shell cat /sdcard/ui.xml | python3 -c "
import re, sys, xml.etree.ElementTree as ET
xml_text = sys.stdin.read()
root = ET.fromstring(xml_text)
for node in root.iter('node'):
    if node.attrib.get('resource-id') == '$res_id':
        m = re.match(r'\[(\d+),(\d+)\]\[(\d+),(\d+)\]', node.attrib.get('bounds', ''))
        if m:
            x1, y1, x2, y2 = map(int, m.groups())
            print((x1 + x2) // 2, (y1 + y2) // 2)
            sys.exit(0)
sys.exit(1)
" 2>/dev/null || true)
  if [ -n "$coords" ]; then
    local x y
    read -r x y <<< "$coords"
    adb shell input tap "$x" "$y"
    return 0
  fi
  return 1
}

echo "Running 13-language visual & crash sweep..."
for LOCALE in "${LOCALES[@]}"; do
  echo "=== Locale: $LOCALE ==="
  adb logcat -c
  dismiss_system_dialogs
  adb shell am force-stop "$APP_ID"
  adb shell cmd locale set-app-locales "$APP_ID" --locales "$LOCALE"
  adb shell am start -W -n "$APP_ID/.MainActivity" >/dev/null
  sleep 4
  dismiss_system_dialogs

  adb exec-out screencap -p > "maestro-artifacts/i18n/${LOCALE}_01_home.png"

  if tap_resource_id "nav_settings"; then
    sleep 2
    adb exec-out screencap -p > "maestro-artifacts/i18n/${LOCALE}_02_settings.png"
  else
    dismiss_system_dialogs
    if tap_resource_id "nav_settings"; then
      sleep 2
      adb exec-out screencap -p > "maestro-artifacts/i18n/${LOCALE}_02_settings.png"
    else
      echo "WARN: Could not locate nav_settings for $LOCALE"
      I18N_FAIL=1
    fi
  fi

  if adb logcat -d | grep -q "FATAL EXCEPTION"; then
    echo "ERROR: FATAL EXCEPTION detected for locale $LOCALE!"
    adb logcat -d | grep -A 25 "FATAL EXCEPTION" || true
    I18N_FAIL=1
  fi
done

adb shell cmd locale set-app-locales "$APP_ID" --locales "" || true

# Generate contact sheets via Pillow
echo "Generating contact sheets..."
python3 -m pip install --quiet pillow || true
python3 - <<'PY'
from pathlib import Path
from PIL import Image, ImageDraw, ImageFont

def build_contact_sheet(image_paths: list[Path], out_path: Path, cols: int = 4, thumb_w: int = 360) -> None:
    if not image_paths:
        print(f"No images for {out_path}")
        return
    opened = []
    for p in image_paths:
        try:
            im = Image.open(p).convert("RGB")
            ratio = thumb_w / im.width
            thumb_h = int(im.height * ratio)
            im = im.resize((thumb_w, thumb_h), Image.Resampling.LANCZOS)
            opened.append((p.name, im))
        except Exception as exc:
            print(f"Skipping {p}: {exc}")
    if not opened:
        return
    label_h = 28
    pad = 12
    cell_w = thumb_w
    cell_h = max(im.height for _, im in opened) + label_h
    rows = (len(opened) + cols - 1) // cols
    sheet = Image.new("RGB", (cols * cell_w + (cols + 1) * pad, rows * cell_h + (rows + 1) * pad), (24, 28, 30))
    draw = ImageDraw.Draw(sheet)
    font = ImageFont.load_default()
    for idx, (name, im) in enumerate(opened):
        r, c = divmod(idx, cols)
        x = pad + c * (cell_w + pad)
        y = pad + r * (cell_h + pad)
        sheet.paste(im, (x, y + label_h))
        draw.text((x + 4, y + 6), name[:44], fill=(240, 244, 244), font=font)
    sheet.save(out_path, optimize=True)
    print(f"Saved {out_path} ({len(opened)} tiles)")

buttons = sorted(Path("maestro-artifacts/buttons").glob("*.png"))
i18n = sorted(Path("maestro-artifacts/i18n").glob("*.png"))
build_contact_sheet(buttons, Path("maestro-artifacts/buttons_contact_sheet.png"), cols=5, thumb_w=320)
build_contact_sheet(i18n, Path("maestro-artifacts/i18n_contact_sheet.png"), cols=4, thumb_w=340)
PY

BUTTON_COUNT=$(find maestro-artifacts/buttons -name "*.png" | wc -l)
I18N_COUNT=$(find maestro-artifacts/i18n -name "*.png" | wc -l)
echo "Captured $BUTTON_COUNT button screenshots and $I18N_COUNT i18n screenshots."

if [ "$MAESTRO_EXIT" -ne 0 ] || [ "$I18N_FAIL" -ne 0 ] || [ "$BUTTON_COUNT" -lt 40 ] || [ "$I18N_COUNT" -lt 26 ]; then
  echo "Verification failed: MAESTRO_EXIT=$MAESTRO_EXIT I18N_FAIL=$I18N_FAIL BUTTON_COUNT=$BUTTON_COUNT I18N_COUNT=$I18N_COUNT"
  exit 1
fi
