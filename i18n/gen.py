# Generates res/values{,-fr,-ar}/strings.xml from the parts/*.py registries.
import glob, re, sys, os
entries = []
plurals = []
def S(key, en, fr, ar): entries.append((key, en, fr, ar))
def P(key, en, fr, ar): plurals.append((key, en, fr, ar))  # each: dict quantity -> text
for f in sorted(glob.glob(os.path.join(os.path.dirname(__file__), 'parts', '*.py'))):
    exec(open(f, encoding='utf-8').read(), {'S': S, 'P': P})
keys = [e[0] for e in entries]
dups = {k for k in keys if keys.count(k) > 1}
if dups: sys.exit(f'duplicate keys: {dups}')
def esc(t):
    t = t.replace('\\', '\\\\').replace('&', '&amp;').replace('<', '&lt;').replace('>', '&gt;')
    t = t.replace("'", "\\'").replace('"', '\\"').replace('\n', '\\n')
    if t[:1] in '@?': t = '\\' + t
    return t
def fmt_specs(t): return sorted(re.findall(r'%(\d+)\$([sdf]|\.\d+f)', t))
problems = []
for k, en, fr, ar in entries:
    for lang, t in (('fr', fr), ('ar', ar)):
        if fmt_specs(t) != fmt_specs(en): problems.append(f'{k} [{lang}] args differ: {fmt_specs(en)} vs {fmt_specs(t)}')
    for lang, t in (('en', en), ('fr', fr), ('ar', ar)):
        bare = re.sub(r'%(\d+\$)?[sdf]|%\d+\$\.\d+f|%%', '', t)
        if '%' in bare: problems.append(f'{k} [{lang}] stray %: {t}')
        if fmt_specs(t) and re.search(r'%[sd]', t): problems.append(f'{k} [{lang}] non-positional arg')
if problems: sys.exit('\n'.join(problems))
res = sys.argv[1]
for folder, idx, header in (('values', 1, True), ('values-fr', 2, False), ('values-ar', 3, False)):
    os.makedirs(f'{res}/{folder}', exist_ok=True)
    lines = ['<?xml version="1.0" encoding="utf-8"?>',
             '<!-- Generated: every text the app shows. Same names in values-fr and values-ar, translated. -->',
             '<resources>']
    if header: lines.append('    <string name="app_name" translatable="false">Wingit</string>')
    for e in entries:
        lines.append(f'    <string name="{e[0]}">{esc(e[idx])}</string>')
    for p in plurals:
        lines.append(f'    <plurals name="{p[0]}">')
        for q, t in p[idx].items():
            lines.append(f'        <item quantity="{q}">{esc(t)}</item>')
        lines.append('    </plurals>')
    lines.append('</resources>\n')
    open(f'{res}/{folder}/strings.xml', 'w', encoding='utf-8').write('\n'.join(lines))
print(len(entries), 'strings,', len(plurals), 'plurals')
