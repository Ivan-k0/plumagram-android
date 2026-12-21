#!/usr/bin/env python3
"""Checks app/src/main/assets/tgx101/strings-*.properties against res/values/strings.xml:
unknown keys, %1$s-style arguments that differ from English, and how many Tgx101 strings are done.
Also counts the app's texts without the Tgx101 prefix that have a Russian text in Tgx101Strings
(standard texts we replaced, or new ones the Telegram language pack may lack).
Usage: python3 scripts/tgx101/lang-check.py [uk]   (no argument = every language file)"""
import os, re, sys, glob, xml.etree.ElementTree as ET

root = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', '..')
en = {}
for e in ET.parse(os.path.join(root, 'app/src/main/res/values/strings.xml')).getroot():
    if e.tag == 'string':
        en[e.get('name')] = ''.join(e.itertext())
ours = [k for k in en if k.startswith('Tgx101')]
ru = set(re.findall(r'RU\.put\(R\.string\.(\w+)', open(os.path.join(root,
    'app/src/main/java/org/thunderdog/challegram/core/Tgx101Strings.java'), encoding='utf-8').read()))
replaced = sorted(k for k in ru if not k.startswith('Tgx101') and k in en)
arg = re.compile(r'%(\d+\$)?[sd]')

def load(path):
    # same rules as java.util.Properties for our simple files: key=value, # comments, \n escapes
    out = {}
    for line in open(path, encoding='utf-8'):
        line = line.rstrip('\n')
        if not line.strip() or line.lstrip().startswith(('#', '!')):
            continue
        k, _, v = line.partition('=')
        out[k.strip()] = v.replace('\\n', '\n')
    return out

files = sys.argv[1:] and [os.path.join(root, 'app/src/main/assets/tgx101/strings-%s.properties' % l) for l in sys.argv[1:]] \
    or sorted(glob.glob(os.path.join(root, 'app/src/main/assets/tgx101/strings-*.properties')))
bad = 0
for f in files:
    tr = load(f)
    lang = os.path.basename(f)[8:-11]
    for k, v in tr.items():
        if k not in en:
            print('%s: unknown key %s' % (lang, k)); bad += 1
        elif sorted(arg.findall(v)) != sorted(arg.findall(en[k])):
            print('%s: %s arguments differ from English' % (lang, k)); bad += 1
    done = sum(1 for k in ours if k in tr)
    print('%s: %d of %d PlumaGram strings (%d%%)' % (lang, done, len(ours), 100 * done // len(ours)))
    missing = [k for k in replaced if k not in tr]
    print('%s: %d of %d replaced or new texts without the prefix%s' % (lang, len(replaced) - len(missing), len(replaced),
        missing and ', missing: ' + ' '.join(missing[:10]) + (' …' if len(missing) > 10 else '') or ''))
sys.exit(1 if bad else 0)
