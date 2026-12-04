#!/usr/bin/env python3
"""Approved road-sign artwork; entirely programmatic."""
from pathlib import Path
from PIL import Image, ImageDraw, ImageFont
root=Path(__file__).resolve().parent
def glyph(color):
    im=Image.new("RGBA",(1000,1000))
    d=ImageDraw.Draw(im)
    def line(points):
        d.line([(round(x*10),round(y*10)) for x,y in points],fill=color,width=120,joint="curve")
    line([(50,92),(50,23)])
    for sign in (-1,1):
        pts=[(50,76),(50,66)]
        for i in range(101):
            t=i/100
            pts.append((50+sign*18*t*t,66-18*(2*t-t*t)))
        pts.append((50+sign*33,48))
        line(pts)
    for pts in [[(50,7),(35,28),(65,28)],[(5,48),(25,33),(25,63)],[(95,48),(75,33),(75,63)]]:
        p=[(x*10,y*10) for x,y in pts]
        d.polygon(p,fill=color)
        d.line(p+[p[0]],fill=color,width=20,joint="curve")
    return im
amber="#FFB914"
# Continuous-corner superellipse; transparent outside the app silhouette.
def app_surface(color):
    from math import sin,cos,pi,copysign
    im=Image.new("RGBA",(1024,1024))
    d=ImageDraw.Draw(im)
    p=[]
    for i in range(721):
        t=2*pi*i/720
        c,s=cos(t),sin(t)
        p.append((512+496*copysign(abs(c)**0.5,c),512+496*copysign(abs(s)**0.5,s)))
    d.polygon(p,fill=color)
    return im
im=app_surface("#303236")
g=glyph(amber).resize((780,780),Image.Resampling.LANCZOS)
g=g.crop(g.getbbox())
im.alpha_composite(g,((1024-g.width)//2,(1024-g.height)//2))
im.resize((256,256),Image.Resampling.LANCZOS).save(root/"icon.png")
tile=Image.new("RGBA",(600,200),amber)
tile.alpha_composite(glyph("#191919").resize((176,176),Image.Resampling.LANCZOS),(12,12))
d=ImageDraw.Draw(tile)
font=ImageFont.truetype("/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf",48)
d.text((196,72),"Standalone",font=font,anchor="lm",fill="#191919")
d.text((196,128),"Turn By Turn",font=font,anchor="lm",fill="#191919")
tile.convert("RGB").save(root/"tile.png")
