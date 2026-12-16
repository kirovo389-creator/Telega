"""Rebrand Android client UI without changing Telegram service terminology."""
import re
from pathlib import Path

LABELS = {'AppName', 'AppNameBeta', 'app_name', 'app_name_short'}
CLIENT_COPY = {
    'TelegramVersion', 'StorageUsageTelegram', 'StorageUsageTelegramLess',
    'ClearTelegramCache', 'TelegramCacheSize', 'OptimizingTelegram',
    'UpdateTelegram',
}
STRING = re.compile(r'(<string\s+name="([^"]+)"[^>]*>)(.*?)(</string>)', re.DOTALL)
PLAIN_BRAND = re.compile(r'(?<![\w/.:@-])(?:Telegram|Телеграм(?:а|у|е|ом)?)(?![\w/:@-]|\.[\w])', re.I)
RU_BRAND = {
    'телеграм': 'Телега', 'телеграма': 'Телеги', 'телеграму': 'Телеге',
    'телеграме': 'Телеге', 'телеграмом': 'Телегой',
}


def brand_resources(root: Path) -> int:
    updated = 0
    for path in sorted(root.glob('values*/strings.xml')):
        russian = re.match(r'^values-(?:ru|b\+ru)(?:[-+]|$)', path.parent.name) is not None
        name = 'Телега' if russian else 'Telega'

        def replace_string(match):
            opening, key, body, closing = match.groups()
            if key in LABELS:
                label = name + (' Beta' if key == 'AppNameBeta' else '')
                return opening + label + closing
            if key not in CLIENT_COPY:
                return match.group(0)
            # Never edit markup, even within selected keys. Keep placeholders intact.
            parts = re.split(r'(<[^>]+>)', body)
            for i in range(0, len(parts), 2):
                parts[i] = PLAIN_BRAND.sub(
                    lambda brand: RU_BRAND.get(brand[0].lower(), name) if russian else name,
                    parts[i],
                )
            return opening + ''.join(parts) + closing

        original = path.read_text(encoding='utf-8')
        branded = STRING.sub(replace_string, original)
        if original != branded:
            path.write_text(branded, encoding='utf-8')
            updated += 1
    return updated
