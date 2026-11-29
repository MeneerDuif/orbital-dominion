s=open('src.html').read()
open('index.html','w').write(s)
d=s.replace('<body class="mob">','<body class="desk">',1).replace('<title>Orbital Dominion</title>','<title>Orbital Dominion Desktop</title>',1)\
   .replace('content="width=device-width,initial-scale=1,maximum-scale=1,user-scalable=no,viewport-fit=cover"','content="width=device-width,initial-scale=1"',1)
assert d.count('class="desk"')==1
open('desktop.html','w').write(d)
print('built')

# itch.io build: one file that picks phone or desktop controls on load
it=open('src.html').read().replace('<body class="mob">','<body class="mob">\n<script>document.body.className=(matchMedia("(pointer: coarse)").matches && Math.min(screen.width,screen.height)<900)?"mob":"desk";</script>',1)
assert it.count('matchMedia("(pointer: coarse)")')==1
open('itch.html','w').write(it)
print('itch built')
