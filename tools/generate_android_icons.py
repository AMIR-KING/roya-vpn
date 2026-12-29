# Regenerate Roya VPN icons from the user's exact artwork.
# Run: PYTHONPATH=~/workspace/tools/pylib python3 tools/generate_android_icons.py [source]
import os, sys
from PIL import Image, ImageDraw, ImageFilter, ImageFont
ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
SRC = sys.argv[1] if len(sys.argv) > 1 else os.path.expanduser('~/workspace/user/files/1000191236_14_3snb.webp')
def out(p): 
    d=os.path.join(ROOT,p); os.makedirs(os.path.dirname(d),exist_ok=True); return d
src = Image.open(SRC).convert('RGB'); w,h = src.size
# Normalize: crop the white outer margin (5% each side), fill white corners with matching pale gradient.
crop = src.crop((int(w*.05),int(h*.05),int(w*.95),int(h*.95))).resize((1024,1024),Image.LANCZOS)
grad = Image.new('RGB',(1024,1024)); gp=grad.load()
for y in range(1024):
    for x in range(1024):
        t=(x+y)/2046; gp[x,y]=(int(255-50*t),int(255-27*t),255)
mask = Image.new('L',(1024,1024),0); mp=mask.load(); cp=crop.load()
for y in range(1024):
    for x in range(1024):
        if min(cp[x,y])>248 and (x<320 or x>704) and (y<320 or y>704): mp[x,y]=255
full = Image.composite(grad,crop,mask.filter(ImageFilter.GaussianBlur(6)))
full.save(out('assets/icon-fullbleed-1024.png'))
def rounded(im,size,ratio=.22):
    im=im.resize((size,size),Image.LANCZOS).convert('RGBA')
    m=Image.new('L',(size*4,size*4),0); ImageDraw.Draw(m).rounded_rectangle([0,0,size*4-1,size*4-1],radius=int(size*4*ratio),fill=255)
    im.putalpha(m.resize((size,size),Image.LANCZOS)); return im
rounded(full,512).save(out('assets/icon-rounded-512.png'))
full.resize((512,512),Image.LANCZOS).save(out('store/play-icon-512.png'))
for name,size in [('mdpi',48),('hdpi',72),('xhdpi',96),('xxhdpi',144),('xxxhdpi',192)]:
    full.resize((size,size),Image.LANCZOS).save(out(f'app/src/main/res/mipmap-{name}/ic_launcher.png'))
    r=full.resize((size*4,size*4),Image.LANCZOS).convert('RGBA')
    m=Image.new('L',(size*4,size*4),0); ImageDraw.Draw(m).ellipse([0,0,size*4-1,size*4-1],fill=255)
    r.putalpha(m); r.resize((size,size),Image.LANCZOS).save(out(f'app/src/main/res/mipmap-{name}/ic_launcher_round.png'))
# Adaptive background: pale gradient matching artwork; foreground: exact rounded tile inside 66dp safe zone.
grad.resize((432,432),Image.LANCZOS).save(out('app/src/main/res/drawable-xxxhdpi/ic_launcher_background.png'))
fg=Image.new('RGBA',(432,432),(0,0,0,0)); fg.alpha_composite(rounded(full,296),(68,68))
fg.save(out('app/src/main/res/drawable-xxxhdpi/ic_launcher_foreground.png'))
# Monochrome: clean solid white R silhouette (polygon union), transparent.
polys=[[(24,22),(66,22),(42,36)],[(24,22),(42,36),(42,56),(24,56)],[(42,36),(66,22),(66,36)],[(66,22),(80,36),(66,36)],[(66,36),(80,36),(66,48)],[(66,48),(80,36),(80,56),(56,56)],[(42,56),(56,56),(66,66),(42,66)],[(24,56),(42,56),(24,84)],[(24,84),(42,56),(42,84)],[(42,62),(63,62),(63,84)],[(63,62),(87,84),(63,84)]]
mono=Image.new('RGBA',(432,432),(0,0,0,0)); d=ImageDraw.Draw(mono)
for p in polys: d.polygon([(x*4,y*4) for x,y in p],fill=(255,255,255,255))
mono.save(out('app/src/main/res/drawable-xxxhdpi/ic_launcher_monochrome.png'))
# Splash + in-app + compose resource
sp=Image.new('RGBA',(768,768),(0,0,0,0)); sp.alpha_composite(rounded(full,512),(128,128)); sp.save(out('app/src/main/res/drawable-nodpi/ic_splash_logo.png'))
full.resize((512,512),Image.LANCZOS).save(out('app/src/main/res/drawable-nodpi/ic_roya_logo.png'))
rounded(full,512).save(out('app/src/main/res/drawable-nodpi/ic_roya_logo_rounded.png'))
rounded(full,128).save(out('app/src/main/res/drawable-nodpi/ic_roya_logo_small.png'))
rounded(full,96).save(out('app/src/main/res/drawable-nodpi/ic_roya_logo_notification.png'))
rounded(full,512).save(out('shared/src/commonMain/composeResources/drawable/ic_origami.png'))
# TV banner 640x360
banner=grad.resize((640,360),Image.LANCZOS).convert('RGBA'); banner.alpha_composite(rounded(full,240),(48,60))
bd=ImageDraw.Draw(banner)
try: font=ImageFont.truetype('/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf',72)
except Exception: font=ImageFont.load_default()
bd.text((330,120),'Roya',font=font,fill=(17,24,39,255)); bd.text((330,200),'VPN',font=font,fill=(10,132,255,255))
banner.convert('RGB').save(out('app/src/main/res/drawable-nodpi/tv_banner.png'))
print('icons generated from',SRC)
