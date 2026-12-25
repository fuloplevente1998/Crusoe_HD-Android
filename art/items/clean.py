"""Remove the paper left inside and under the painted items, put a soft shadow there."""
import cv2,numpy as np,sys,os
from concurrent.futures import ProcessPoolExecutor
HERE=os.path.dirname(os.path.abspath(__file__))+'/';S=os.path.join(HERE,'build','')
CAMP=[82,10,15,85,34,117,88,50,87,60];EXP=list(range(120,144));WORN=list(range(99,120))+[14,45,55]
WORN.remove(117)
def paper(im):
    """Pixels that look like paper: light, warm, barely saturated."""
    rgb=im[:,:,2::-1].astype(np.float32);mx=rgb.max(2);mn=rgb.min(2)
    return (mx>205)&(mx-mn<72)&(mx-mn>8)&(rgb[:,:,0]>=rgb[:,:,1]-2)&(rgb[:,:,1]>=rgb[:,:,2]-2)
def sand(im):
    rgb=im[:,:,2::-1].astype(np.float32);mx=rgb.max(2);mn=rgb.min(2);sat=(mx-mn)/np.maximum(mx,1)
    return (mx>128)&(sat<.52)&(rgb[:,:,0]>=rgb[:,:,1])&(rgb[:,:,1]>=rgb[:,:,2]-4)
def components(mask,least):
    n,l,s,_=cv2.connectedComponentsWithStats(mask.astype(np.uint8),connectivity=4)
    return [(l==i,s[i]) for i in range(1,n) if s[i,4]>=least]
def clean(i,holes=(),stain=.45,flat=5.5,least=60,keep=(),shadow=True,safe=(),seeds=(),tol=30,heal=(),rims=2,specks=30,ropes=()):
    im=cv2.imread(S+f'cells/{i}.png',-1);h,w=im.shape[:2];a=im[:,:,3]
    for q in heal:   # the same bed, seen without the hole
        m=np.zeros((h,w),np.uint8);cv2.fillPoly(m,[np.int32(q)],1);use=(m>0)&(cv2.erode(a,np.ones((5,5),np.uint8))<235)
        soft=cv2.GaussianBlur(use.astype(np.float32),(0,0),1.2)[:,:,None]*(m>0)[:,:,None];other=cv2.resize(cv2.imread(S+'cells/85.png',-1),(w,h))
        im[:,:,:3]=(im[:,:,:3]*(1-soft)+other[:,:,:3]*soft).astype(np.uint8);im[:,:,:3][use]=other[:,:,:3][use];im[:,:,3][use]=other[:,:,3][use];a=im[:,:,3]
    guard=np.zeros((h,w),np.uint8)
    for q in safe:cv2.fillPoly(guard,[np.int32(q)],1)
    guard=guard>0
    solid=a>40;gone=np.zeros((h,w),bool)
    # paper caught between the parts: large, flat and light
    p=paper(im)&solid&~guard
    soft=cv2.GaussianBlur(im[:,:,:3].astype(np.float32),(0,0),2);rough=np.abs(im[:,:,:3]-soft).max(2)
    if holes is not None:
        flatp=p&(cv2.blur(rough,(5,5))<flat)
        for m,s in components(p,least):
            if (m&flatp).sum()<least*.5 or s[4]==0:continue
            if any(m[y-3:y+4,x-3:x+4].any() for x,y in keep):continue
            if holes and not any(m[max(0,y-4):y+5,max(0,x-4):x+5].any() for x,y in holes):continue
            gone|=m
    for x,y in seeds:
        m=np.zeros((h+2,w+2),np.uint8);cv2.floodFill(im[:,:,:3].copy(),m,(int(x),int(y)),0,(tol,)*3,(tol,)*3,4|cv2.FLOODFILL_MASK_ONLY|cv2.FLOODFILL_FIXED_RANGE|(1<<8))
        m=m[1:-1,1:-1]>0
        if m.sum()<4000:gone|=m
        else:print(i,'seed runs away',x,y,m.sum())
    # the sandy patch under it: reached from outside, in the lower part only
    ground=np.zeros((h,w),bool)
    if stain:
        s=sand(im)&solid&~guard;s[:int(h*stain)]=False
        edge=cv2.dilate((~solid|gone).astype(np.uint8),np.ones((3,3),np.uint8))>0
        for m,st in components(s,25):
            if (m&edge).sum()>=6:
                if any(m[y-3:y+4,x-3:x+4].any() for x,y in keep):continue
                ground|=m
    cut=gone|ground
    cut=(cv2.dilate(cut.astype(np.uint8),np.ones((3,3),np.uint8))>0)&~(guard&~gone)
    b=a.copy();b[cut]=0
    # the pale fringe left by the old cutout
    light=(im[:,:,:3].max(2)>150)&(im[:,:,:3].max(2).astype(int)-im[:,:,:3].min(2)<95)
    for _ in range(rims):
        rim=(cv2.erode((b>40).astype(np.uint8),np.ones((3,3),np.uint8))==0)&(b>0)
        b[rim&light&~(guard&~cv2.dilate(cut.astype(np.uint8),np.ones((5,5),np.uint8)).astype(bool))]=0
    keepbig=np.zeros((h,w),bool)
    for m,s in components(b>40,specks):keepbig|=m
    b[~(cv2.dilate(keepbig.astype(np.uint8),np.ones((3,3),np.uint8))>0)]=0
    b=np.minimum(cv2.GaussianBlur(b,(0,0),.7),np.where(b>0,255,cv2.GaussianBlur(b,(0,0),.7)))
    out=im.copy();out[:,:,3]=b
    # bleed colours under the new edge
    c=out[:,:,:3].astype(np.float32);wgt=(b>200).astype(np.float32)[:,:,None]
    spread=cv2.GaussianBlur(c*wgt,(0,0),2);den=cv2.GaussianBlur(wgt,(0,0),2);den=den[:,:,None] if den.ndim==2 else den
    fill=spread/np.maximum(den,1e-3);thin=(b<200)
    out[:,:,:3][thin]=np.clip(fill,0,255).astype(np.uint8)[thin]
    if ropes:
        big=cv2.resize(out,None,fx=4,fy=4,interpolation=cv2.INTER_CUBIC);under=np.zeros_like(big)
        for (x0,y0),(x1,y1) in ropes:
            p0,p1=(int(x0*4),int(y0*4)),(int(x1*4),int(y1*4))
            cv2.line(under,p0,p1,(22,38,58,255),9,cv2.LINE_AA);n=int(np.hypot(x1-x0,y1-y0)/2.1)
            for k in range(n):
                q=lambda t,o:(int(p0[0]+(p1[0]-p0[0])*t/n+o),int(p0[1]+(p1[1]-p0[1])*t/n))
                cv2.line(under,q(k+.15,-1),q(k+.7,1),(92,148,190,255) if k%2 else (70,118,160,255),4,cv2.LINE_AA)
        ua=under[:,:,3:]/255.;oa=big[:,:,3:]/255.;ta=oa+ua*(1-oa)
        mixed=(big[:,:,:3]*oa+under[:,:,:3]*ua*(1-oa))/np.maximum(ta,1e-4)
        out=cv2.resize(np.dstack([mixed,ta*255]).clip(0,255).astype(np.uint8),(w,h),interpolation=cv2.INTER_AREA)
    if shadow and ground.any():
        sh=np.zeros((h,w),np.float32);sh[ground]=1;sh=cv2.GaussianBlur(sh,(0,0),5)*.42
        sh[:int(h*stain)]*=0
        fa=out[:,:,3].astype(np.float32)/255;ta=fa+sh*(1-fa)
        col=np.array([14,24,20],np.float32)
        rgb=(out[:,:,:3]*fa[:,:,None]+col*(sh*(1-fa))[:,:,None])/np.maximum(ta,1e-4)[:,:,None]
        out=np.dstack([rgb,ta*255]).clip(0,255).astype(np.uint8)
    cv2.imwrite(S+f'clean/{i}.png',out);return i
OPT={}
exec(open(HERE+'marks.py').read())
def run(i):return clean(i,**OPT.get(i,{}))
def show(ids,name,size=300,cols=6):
    rows=-(-len(ids)//cols);o=np.zeros((rows*size,cols*size,3),np.float32)+np.array([62,92,70])
    for k,i in enumerate(ids):
        im=cv2.resize(cv2.imread(S+f'clean/{i}.png',-1),(size,size),interpolation=cv2.INTER_AREA).astype(np.float32);a=im[:,:,3:]/255
        y,x=k//cols*size,k%cols*size;o[y:y+size,x:x+size]=o[y:y+size,x:x+size]*(1-a)+im[:,:,:3]*a
        o=o.astype(np.uint8).copy();cv2.putText(o,str(i),(x+5,y+20),0,.6,(120,240,255),2);o=o.astype(np.float32)
    cv2.imwrite(S+name,o.astype(np.uint8))
if __name__=='__main__':
    os.makedirs(S+'clean',exist_ok=True)
    ids=eval(sys.argv[1])
    with ProcessPoolExecutor(4) as x:list(x.map(run,ids))
    show(ids,sys.argv[2],int(sys.argv[3]) if len(sys.argv)>3 else 300,int(sys.argv[4]) if len(sys.argv)>4 else 6)
