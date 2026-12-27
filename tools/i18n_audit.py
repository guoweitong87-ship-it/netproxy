#!/usr/bin/env python3
"""英文覆盖审计：扫描布局与 Java 中面向用户的中文文案，检查 I18n 字典是否覆盖。
用法：python3 tools/i18n_audit.py [--strict]
--strict 时发现缺失即退出码 1（build.sh 默认启用）。
动态拼接输出（Ops/Brain/Extras 报告）由 I18n.PHRASES 短语表覆盖，单独统计。"""
import re, sys, glob
import os
root = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
i18 = open(root + '/src/com/feiyu/netproxy/I18n.java').read()
keys = set(re.findall(r'EN\.put\("((?:[^"\\]|\\.)*)"', i18))
blk = i18[i18.find('private static final String[][] PHRASES'):i18.find('};', i18.find('private static final String[][] PHRASES'))]
pk = set(a for a, b in re.findall(r'\{"((?:[^"\\]|\\.)*)", "((?:[^"\\]|\\.)*)"\}', blk))
rules = re.findall(r'\.startsWith\("((?:[^"\\]|\\.)*)"\)', i18)
EXCLUDE_FILES = {'ChatPage.java', 'I18n.java'}   # ChatPage 的大段中文是发给模型的提示词
miss = []
def covered(s):
    if s in keys or s in pk: return True
    if re.match(r'^[0-9]+ (个|条)$', s): return True
    if any(s.startswith(r) for r in rules): return True
    return False
for f in sorted(glob.glob(root + '/res/layout/*.xml')):
    s = open(f).read()
    for m in re.findall(r'android:(?:text|hint|contentDescription)="([^"]*)"', s):
        if re.search(r'[\u4e00-\u9fff]', m) and not covered(m):
            miss.append((f.split('/')[-1], m))
for f in sorted(glob.glob(root + '/src/com/feiyu/netproxy/*.java')):
    if f.split('/')[-1] in EXCLUDE_FILES: continue
    s = re.sub(r'//.*', '', open(f).read())
    s = re.sub(r'/\*[\s\S]*?\*/', '', s)
    for lit in set(re.findall(r'"((?:[^"\\]|\\.)*)"', s)):
        if not re.search(r'[\u4e00-\u9fff]', lit): continue
        if covered(lit): continue
        if any(t in lit for t in ("echo '", 'echo "', '$f', '>>', 'cat /data', 'fi', '&& mv')): continue
        # 逐行（\n 分隔）全被覆盖也算
        if all(covered(l) or not re.search(r'[\u4e00-\u9fff]', l) for l in lit.split('\\n')): continue
        if len(lit) < 2 and lit not in keys: continue
        miss.append((f.split('/')[-1], lit))
for f, m in miss:
    print(f + ': ' + m[:90])
print('未覆盖条目:', len(miss))
sys.exit(1 if (miss and '--strict' in sys.argv) else 0)
