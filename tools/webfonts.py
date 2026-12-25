#!/usr/bin/env python3
"""Makes the web version's fonts: python3 tools/webfonts.py FOLDER

The browser gives the game no fonts of its own, so the page brings them. FOLDER holds the originals
(all under the SIL Open Font License):
  colr.ttf   Noto Color Emoji (googlefonts/noto-emoji, Noto-COLRv1.ttf)
  sym1.ttf   Noto Sans Symbols, sym2.ttf  Noto Sans Symbols 2, math.ttf  Noto Sans Math (google/fonts)
Writes to web/src/wasmJsMain/resources/fonts: rubik and suez_one as in the app, symbols.ttf (arrows,
stars and marks used in the game's texts) and emoji.ttf (every emoji in the game, plus common ones
for names and messages). Run it again when a text uses a new symbol; WebFontsTest says when.
"""
import os, re, sys
from fontTools import subset, merge
from fontTools.ttLib import TTFont

root = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
src = sys.argv[1]
out = os.path.join(root, 'web/src/wasmJsMain/resources/fonts')
os.makedirs(out, exist_ok=True)
fonts = os.path.join(root, 'shared/src/androidMain/res/font')

text = ''
for base in ('shared/src/androidMain/res/values', 'shared/src/androidMain/res/values-iw', 'shared/src/sharedMain', 'shared/src/wasmJsMain', 'shared/src/commonMain', 'web/src/wasmJsMain/kotlin', 'remote'):
    for d, _, fs in os.walk(os.path.join(root, base)):
        for f in fs:
            if f.endswith(('.xml', '.kt', '.json')):
                text += open(os.path.join(d, f), encoding='utf-8').read()
used = {ord(c) for c in text if ord(c) > 0x7F}
colored = {ord(a) for a in re.findall('(.)\ufe0f', text)}

rubik = set(TTFont(os.path.join(fonts, 'rubik.ttf')).getBestCmap())
color = set(TTFont(os.path.join(src, 'colr.ttf')).getBestCmap())
missing = used - rubik
# Drawn in color wherever there is a colored form, as phones do, except the plain button marks.
plain = {0x25B6, 0x23F8, 0x21A9, 0x2714}
parts, left = [], {c for c in missing if c < 0x1F000 and (c not in color or c in plain) and c not in colored and not (0x2060 <= c <= 0x206F)}
for name in ('sym2', 'sym1', 'math'):
    cm = set(TTFont(os.path.join(src, name + '.ttf')).getBestCmap())
    mine = left & cm
    left -= mine
    if mine:
        parts.append((name, mine))
extra = {ord(c) for c in '😀😁😂😃😄😅😆😉😊😋😎😍😘🥰😜🤔🤗🤩😏😐😑🙄😮😲😴😌😛😝😢😭😤😠😡🤯😱😨😰😥😓🤤🥳😇🤠🤓😈👿🤡👋👍👎👏🙌🙏💪👊✊🤞🤟🤘👌👉👈👇☝❤🧡💛💚💙💜🖤🤍🤎💕💞💓💘💝🐶🐱🐭🐹🐰🦊🐻🐼🐨🐯🦁🐮🐷🐸🐵🐔🐧🐦🐤🦄🐝🦋🐙🦈🐳🐬🐍🦎🦖🦕🌸🌹🌻🌞🌝🌛🌍🌎🌏🍎🍌🍉🍇🍓🍒🍑🍍🥑🍔🍟🍕🌭🌮🍿🍩🍪🎂🍰🍫🍬🍭⚽🏀🏈⚾🎾🏐🎳🎸🎺🎻🥁🚀🚗🚓🚒✈🚁🚲⏰💯✅❌❓❗💬💭💸💵🔑🔨🎊🎈📱💻🖥🕹🏋🏊🤸🥷🧛🧟🧜🧚👸🤴👑🦸🦹🎒🔎🔤📤🔳🕘🖼✉'}
emoji = ({c for c in missing if c in color and (c not in plain or c in colored)} | (extra & color) | {0x200D, 0xFE0F, 0x20E3})

def cut(font, codes, dest):
    o = subset.Options(); o.layout_features = ['*']; o.name_IDs = [0, 1, 2, 13, 14]; o.hinting = False; o.notdef_outline = True
    s = subset.Subsetter(o); s.populate(unicodes=codes)
    f = TTFont(font); s.subset(f); f.save(dest)

tmp = []
for name, codes in parts:
    p = os.path.join(src, f'_part_{name}.ttf')
    f = TTFont(os.path.join(src, name + '.ttf'))
    if 'fvar' in f:
        from fontTools.varLib import instancer
        f = instancer.instantiateVariableFont(f, {'wght': 500}); f.save(p); cut(p, codes, p)
    else:
        cut(os.path.join(src, name + '.ttf'), codes, p)
    f = TTFont(p)
    for t in ('GSUB', 'GPOS', 'GDEF', 'MATH', 'vhea', 'vmtx', 'VORG', 'STAT', 'meta', 'DSIG'):
        if t in f: del f[t]
    if f['head'].unitsPerEm != 1000:
        from fontTools.ttLib.scaleUpem import scale_upem
        scale_upem(f, 1000)
    f.save(p); tmp.append(p)
merge.Merger().merge(tmp).save(os.path.join(out, 'symbols.ttf'))
cut(os.path.join(src, 'colr.ttf'), emoji, os.path.join(out, 'emoji.ttf'))
for name in ('rubik.ttf', 'suez_one.ttf'):
    f = TTFont(os.path.join(fonts, name))
    # The hyphen that never ends a line (Wi\u2011Fi) looks like any other.
    for t in f['cmap'].tables:
        if t.isUnicode() and 0x2D in t.cmap: t.cmap.setdefault(0x2011, t.cmap[0x2D])
    f.save(os.path.join(out, name))
print('symbols', {n: ''.join(map(chr, sorted(c))) for n, c in parts}, 'not covered', [hex(c) for c in left if c not in emoji])
