#!/usr/bin/env python3
"""Apply Telega's local name and provider aliases without touching icons or FCM."""
from pathlib import Path

from telega_brand_strings import brand_resources

NEW_PKG, OLD_PKG = "org.telega.messenger", "org.telegram.messenger"

for p in [
    Path("TMessagesProj_App/src/main/AndroidManifest.xml"),
    Path("TMessagesProj/src/main/AndroidManifest.xml"),
]:
    if not p.exists():
        continue
    t = p.read_text(encoding="utf-8")
    t2 = t.replace(f"{OLD_PKG}.provider", f"{NEW_PKG}.provider")
    t2 = t2.replace(f"{OLD_PKG}.passthrough", f"{NEW_PKG}.passthrough")
    t2 = t2.replace(f"{OLD_PKG}.channel_content", f"{NEW_PKG}.channel_content")
    t2 = t2.replace(f"{OLD_PKG}.notification", f"{NEW_PKG}.notification")
    t2 = t2.replace('android:label="Telegram"', 'android:label="Telega"')
    p.write_text(t2, encoding="utf-8")

# Only the fork name and confirmed device-local UI strings are Telega branding.
# Telegram service names, protocol identifiers, URLs and attribution remain intact.
print(f"Branded {brand_resources(Path('TMessagesProj/src/main/res'))} locale files")
