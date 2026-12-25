"""The plain raft: trunks, cross bars and lashings of the painted sailing raft, without mast and sail."""
from PIL import Image,ImageDraw,ImageFilter,ImageEnhance,ImageChops
import random,numpy as np
import os
S=os.path.join(os.path.dirname(os.path.abspath(__file__)),'build','')
src=Image.open(S+'clean/138.png');src=src.resize((src.width*4,src.height*4),Image.LANCZOS)
A=24.3;rot=src.rotate(-A,resample=Image.BICUBIC,expand=True)
def cutp(poly,feather=1.5,img=src):
    m=Image.new('L',img.size,0);ImageDraw.Draw(m).polygon(poly,fill=255);m=m.filter(ImageFilter.GaussianBlur(feather))
    o=img.copy();o.putalpha(ImageChops.multiply(img.getchannel('A'),m));return o
def put(dst,im,dx,dy):
    t=Image.new('RGBA',dst.size,(0,0,0,0));t.paste(im,(round(dx),round(dy)));dst.alpha_composite(t)
def light(im,f):
    a=im.getchannel('A');o=ImageEnhance.Brightness(im.convert('RGB')).enhance(f);o.putalpha(a);return o
HH=96
def band(x0,y0,x1,y1,w=None):return rot.crop((x0,y0,x1,y1)).resize((w or x1-x0,HH),Image.LANCZOS)
strips=[band(765,1202,1045,1297),band(795,1110,975,1199,200),band(765,1202,1045,1297).transpose(Image.FLIP_LEFT_RIGHT)]
heads=[band(505,1101,650,1204),band(478,1197,645,1301)]
tails=[band(1105,1110,1201,1201),band(1100,1202,1182,1288)]
def face(im,r=40):
    m=Image.new('L',im.size,0);d=ImageDraw.Draw(m);d.rectangle((r,1,im.width,HH-2),fill=255);d.ellipse((1,1,2*r+4,HH-2),fill=255);im=im.copy();im.putalpha(ImageChops.multiply(im.getchannel('A'),m.filter(ImageFilter.GaussianBlur(1))));return im
def butt(im,r=26):
    m=Image.new('L',im.size,0);d=ImageDraw.Draw(m);d.rectangle((0,1,im.width-r,HH-2),fill=255);d.ellipse((im.width-2*r,1,im.width-1,HH-2),fill=255);im=im.copy();im.putalpha(ImageChops.multiply(im.getchannel('A'),m.filter(ImageFilter.GaussianBlur(1))));return im
heads=[face(h) for h in heads];tails=[butt(t) for t in tails]
def join(a,b,over=16):
    """b continues a with a soft seam."""
    o=Image.new('RGBA',(a.width+b.width-over,HH),(0,0,0,0));o.paste(a,(0,0))
    m=Image.new('L',b.size,255);p=m.load()
    for x in range(over):
        for y in range(HH):p[x,y]=int(255*x/over)
    t=o.copy();t.paste(b,(a.width-over,0));mm=Image.new('L',o.size,0);mm.paste(m,(a.width-over,0));return Image.composite(t,o,mm)
def log(seed,length):
    r=random.Random(seed);im=heads[seed%2];k=seed
    while im.width<length-60:im=join(im,strips[k%3]);k+=1
    im=im.crop((0,0,length-60,HH));im=join(im,tails[(seed//2)%2])
    big=Image.new('RGBA',(length+120,HH+40),(0,0,0,0));big.paste(im,(20,20))
    # a round trunk: darker below
    g=Image.linear_gradient('L').resize(big.size);dark=Image.new('RGBA',big.size,(24,10,2,255));dark.putalpha(ImageChops.multiply(big.getchannel('A'),g.point(lambda v:max(0,int((v-120)*.55)))));big.alpha_composite(dark)
    return light(big,r.uniform(.93,1.12)).rotate(A,resample=Image.BICUBIC,expand=True)
bar=cutp([(292,834),(562,900),(562,953),(420,916),(292,884)])
lash=cutp([(228,826),(262,812),(300,832),(304,880),(286,918),(262,930),(244,900),(232,862)],2)
end=cutp([(664,925),(742,934),(752,962),(738,990),(664,979)])
W,H=1500,1100
out=Image.new('RGBA',(W,H),(0,0,0,0));logs=out.copy()
n=7;sx,sy=80,21;ox,oy=60,690   # front end of the first log
rows=[]
for i in range(n):
    L=log([4,1,2,7,0,5,3][i],[700,722,690,714,700,726,696][i]);j=[0,12,-8,9,-9,10,0][i]
    x=ox+i*sx+j;y=oy+i*sy-j*.45;t=Image.new('RGBA',(W,H),(0,0,0,0));t.paste(L,(round(x-20),round(y-L.height+HH*.9+38)))
    # the next trunk's shade on this one
    logs.alpha_composite(t)
out.alpha_composite(logs)
def cross(at):
    bx=ox+at-262;by=oy-at*.4515-812+2;c=Image.new('RGBA',(W,H),(0,0,0,0))
    x0=bx+262-14;x1=x0+(n-1)*sx+62
    top=lambda x:by+834+(x-(bx+262))*.2620
    for k in range(4):
        dx=k*230;b=bar;put(c,b,bx+dx-30,top(bx+dx+262)-834)
    m=Image.new('L',(W,H),0);ImageDraw.Draw(m).rectangle((x0,0,x1,H),fill=255);c.putalpha(ImageChops.multiply(c.getchannel('A'),m))
    put(c,end,x1-672,top(x1-8)-925)
    a=ImageChops.offset(c.getchannel('A'),5,18).filter(ImageFilter.GaussianBlur(6)).point(lambda v:int(v*.65))
    sh=Image.new('RGBA',(W,H),(20,8,2,0));sh.putalpha(ImageChops.multiply(a,logs.getchannel('A')));out.alpha_composite(sh);out.alpha_composite(c)
    for i in range(n):put(out,light(lash,[1,.94,1.06][i%3]),bx+i*sx,by+i*sx*.262)
cross(540);cross(165)
def cell(i):
    im=Image.open(S+f'clean/{i}.png') if i in(50,) else Image.open(S+f'cells/{i}.png');return im.crop(im.getchannel('A').point(lambda v:255 if v>90 else 0).getbbox())
def stand(im,w,x,y,shade=True):
    im=im.resize((w,round(im.height*w/im.width)),Image.LANCZOS)
    if shade:
        s=Image.new('RGBA',(W,H),(0,0,0,0));ImageDraw.Draw(s).ellipse((x-w*.55,y-w*.24,x+w*.75,y+w*.16),fill=(16,7,2,150));s=s.filter(ImageFilter.GaussianBlur(10));s.putalpha(ImageChops.multiply(s.getchannel('A'),logs.getchannel('A')));out.alpha_composite(s)
    put(out,im,x-w/2,y-im.height)
if 1:
    stand(cell(50),205,655,610);stand(cell(91),165,985,690)
b=out.getchannel('A').point(lambda v:255 if v>60 else 0).getbbox();
deck=out.crop(b)
C=1254;cell_=Image.new('RGBA',(C,C),(0,0,0,0));k=(C-44)/deck.width;d=deck.resize((C-44,round(deck.height*k)),Image.LANCZOS)
base=C-36
s=Image.new('RGBA',(C,C),(0,0,0,0));a=Image.new('L',(C,C),0);a.paste(d.getchannel('A'),(22+10,base-d.height+34));a=a.filter(ImageFilter.GaussianBlur(20)).point(lambda v:int(v*.4));s=Image.merge('RGBA',[Image.new('L',(C,C),v) for v in(14,24,20)]+[a])
cell_.alpha_composite(s);cell_.alpha_composite(d,(22,base-d.height));cell_.resize((314,314),Image.LANCZOS).save(S+'new/94.png')
