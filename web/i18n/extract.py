"""Collect every English string the game passes through T(), plus static HTML text and data-table fields."""
import re, json, html
from html.parser import HTMLParser

src = open('../src.html').read()
script_start = src.index('<script>\n{\n// =============== LANGUAGE')
markup, code = src[:script_start], src[script_start:]
keys = []
def add(k):
    k = k.strip() if isinstance(k, str) else k
    if k and k not in keys and re.search(r'[A-Za-z]', k):
        keys.append(k)

# ---- T('...') and T("...")
for m in re.finditer(r"\bT\(\s*'((?:[^'\\]|\\.)*)'\s*\)", code):
    add(m.group(1).replace("\\'", "'"))

# ---- T`...` tagged templates, with nested ${...}
def read_template(i):
    """i points just after the opening backtick. Returns (key, end_index)."""
    out, n = '', 0
    while True:
        c = code[i]
        if c == '\\':
            out += code[i+1]; i += 2; continue
        if c == '`':
            return out, i + 1
        if c == '$' and code[i+1] == '{':
            i += 2; depth = 1
            while depth:
                c = code[i]
                if c == '`':
                    _, i = read_template(i + 1); continue
                if c in "'\"":
                    q = c; i += 1
                    while code[i] != q:
                        i += 2 if code[i] == '\\' else 1
                    i += 1; continue
                if c == '{': depth += 1
                elif c == '}': depth -= 1
                i += 1
            out += '{%d}' % n; n += 1
            continue
        out += c; i += 1

for m in re.finditer(r'\bT`', code):
    k, _ = read_template(m.end())
    add(k)

# ---- data tables (English source values)
def grab(pattern, group=1):
    for m in re.finditer(pattern, code):
        add(m.group(group).replace("\\'", "'"))
lv = code[code.index('const LEVELS = ['):code.index('];', code.index('const LEVELS = ['))]
for m in re.finditer(r"\{n:'((?:[^'\\]|\\.)*)', b:'((?:[^'\\]|\\.)*)'", lv):
    add(m.group(1)); add(m.group(2).replace("\\'", "'"))
sk = code[code.index('const SKINS=['):code.index('];', code.index('const SKINS=['))]
for m in re.finditer(r"name:'((?:[^'\\]|\\.)*)'.*?desc:'((?:[^'\\]|\\.)*)'", sk):
    add(m.group(1)); add(m.group(2).replace("\\'", "'"))
ac = code[code.index('const ACH=['):code.index('];', code.index('const ACH=['))]
for m in re.finditer(r"name:'([^']*)', desc:'([^']*)'.*?reward:'([^']*)'", ac):
    for g in (1, 2, 3): add(m.group(g))
sm = code[code.index('const SHAPE_MAPS = {'):code.index('// =============== STATE')]
grab_in = lambda text, pat: [add(m.group(1)) for m in re.finditer(pat, text)]
grab_in(sm, r"\{name:'([^']*)'")
for nm in ['TYPES', 'PERS', 'CLASSES', 'FACTIONS']:
    i = code.index('const ' + nm)
    blk = code[i:code.index(';\n', i)]
    grab_in(blk, r"(?:name|label|pl):\s*'([^']+)'")
cos = code[code.index('const COS='):code.index('};', code.index('const COS='))]
grab_in(cos, r"label:'([^']*)'")
grab_in(cos, r"\['[a-z]+','([^']+)'")
mp = code[code.index('const MAPS=['):code.index('];', code.index('const MAPS=['))]
grab_in(mp, r"\['[^']+','([^']+)'")
co = code[code.index('const COLORS=['):code.index('];', code.index('const COLORS=['))]
grab_in(co, r"\['([^']+)','#")

# ---- static HTML: text nodes, data-ti blocks, attributes
class P(HTMLParser):
    def __init__(s):
        super().__init__(convert_charrefs=False); s.skip = 0; s.ti = None; s.depth = 0
    def handle_starttag(s, tag, attrs):
        a = dict(attrs)
        for at in ('aria-label', 'title', 'placeholder', 'alt'):
            if a.get(at): add(a[at])
        if tag in ('script', 'style'): s.skip += 1
P().feed(markup)
class Q(HTMLParser):
    def __init__(s):
        super().__init__(convert_charrefs=True); s.skip = 0; s.inti = 0
    def handle_starttag(s, tag, attrs):
        if tag in ('script', 'style'): s.skip += 1
        if 'data-ti' in dict(attrs): s.inti += 1
    def handle_endtag(s, tag):
        if tag in ('script', 'style'): s.skip -= 1
        if tag == 'li' and s.inti: s.inti -= 1
    def handle_data(s, d):
        if not s.skip and not s.inti: add(d)
Q().feed(markup[markup.index('<body'):])
for m in re.finditer(r'<li data-ti>(.*?)</li>', markup, re.S):
    add(m.group(1))

json.dump(keys, open('keys.json', 'w'), ensure_ascii=False, indent=0)
print(len(keys), 'keys')
