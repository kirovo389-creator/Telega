#!/usr/bin/env python3
"""Run the pure-Java quick-access model checks without Gradle or an APK."""
from pathlib import Path
import subprocess
from tempfile import TemporaryDirectory
from xml.etree import ElementTree

root = Path(__file__).resolve().parents[2]
src = root / 'TMessagesProj/src/main'
ui = src / 'java/org/telegram/ui'
model = (ui / 'TelegaQuickAccessModel.java').read_text()
imports = '\n'.join(line for line in model.splitlines() if line.startswith('import '))
implementation = '\n'.join(line for line in model.splitlines()
                           if not line.startswith(('import ', 'package ')))
program = r'''
public class QuickAccessSmoke {
    static void expect(boolean pass, String label) {
        if (!pass) throw new AssertionError(label);
        System.out.println(label);
    }
    public static void main(String[] args) {
        String canonical = TelegaQuickAccessModel.address(" t.me/ExampleNews/17/ ");
        expect("https://t.me/examplenews/17".equals(canonical), "1. Canonical save destination");
        expect(TelegaQuickAccessModel.address("https://t.me.evil.org/TestName") == null
            && TelegaQuickAccessModel.address("https://t.me@evil.org/TestName") == null
            && TelegaQuickAccessModel.address("https://someone@t.me/TestName") == null
            && TelegaQuickAccessModel.address("https://t.me/proxy") == null
            && TelegaQuickAccessModel.address("https://t.me/TestName?start=run") == null
            && TelegaQuickAccessModel.address("file:///data/data/TestName") == null,
            "2. Rejects external hosts, embedded identities, protocols and action links");
        expect("https://t.me/+Invite_CODE".equals(TelegaQuickAccessModel.address("https://t.me/+Invite_CODE"))
            && "https://t.me/c/123/444".equals(TelegaQuickAccessModel.address("https://t.me/c/123/444")),
            "3. Accepts private post and invite links without changing case-sensitive token");
        TelegaQuickAccessModel.Entry a = new TelegaQuickAccessModel.Entry(canonical,"Daily Brief","News",false);
        TelegaQuickAccessModel.Entry b = new TelegaQuickAccessModel.Entry("https://t.me/teamtasks","Team","Work",true);
        TelegaQuickAccessModel.Entry c = new TelegaQuickAccessModel.Entry("https://t.me/othernews","Other","NEWS",false);
        List<TelegaQuickAccessModel.Entry> entries = java.util.Arrays.asList(a,b,c);
        expect(TelegaQuickAccessModel.exists(entries, canonical, null)
            && !TelegaQuickAccessModel.exists(entries, canonical, a), "4. De-dup prevents repeats while permitting same entry edits");
        expect(TelegaQuickAccessModel.visible(entries,"brief EXAMPLENEWS",null).equals(java.util.Arrays.asList(a)),
            "5. Case-insensitive multiword search spans title and URL");
        expect(TelegaQuickAccessModel.visible(entries,"","news").equals(java.util.Arrays.asList(a,c)),
            "6. Exact case-insensitive tag filter");
        expect(TelegaQuickAccessModel.visible(entries,"",null).equals(java.util.Arrays.asList(b,a,c)),
            "7. Pinned group first with regular insertion order preserved");
        expect(TelegaQuickAccessModel.export(TelegaQuickAccessModel.visible(entries,"","work"))
            .equals("Team [Work] — https://t.me/teamtasks"), "8. Text export includes only the selected view");
        expect(TelegaQuickAccessModel.clean("  My\nlink  ").equals("My link"),
            "9. Editable labels cannot create extra export rows");
    }
}
'''
with TemporaryDirectory() as temp:
    file = Path(temp) / 'QuickAccessSmoke.java'
    file.write_text(imports + '\n' + program + '\n' + implementation)
    subprocess.run(['java', str(file)], check=True)
keys = []
for locale in ('values', 'values-ru'):
    doc = ElementTree.parse(src / 'res' / locale / 'telega_quick_access.xml')
    keys.append({node.attrib['name'] for node in doc.getroot()})
assert keys[0] == keys[1]
print('Resource key parity confirmed for the default and Russian locales.')
