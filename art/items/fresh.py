"""Pictures of their own for the things that shared a recoloured neighbour."""
import cv2,numpy as np
import os
HERE=os.path.dirname(os.path.abspath(__file__))+'/';S=HERE+'build/';P=HERE+'plates/'
C=314
def load(p):return cv2.imread(p,-1)
def trim(im):
    a=im[:,:,3]>40;y=np.where(a.any(1))[0];x=np.where(a.any(0))[0];return im[y[0]:y[-1]+1,x[0]:x[-1]+1]
def premul(im,size):
    f=im.astype(np.float32);f[:,:,:3]*=f[:,:,3:]/255;f=cv2.resize(f,size,interpolation=cv2.INTER_AREA);f[:,:,:3]/=np.maximum(f[:,:,3:]/255,1e-3);return f.clip(0,255)
def tone(f,gain=(1,1,1),sat=1.15,con=1.12,mid=118):
    c=f[:,:,:3]*np.array(gain,np.float32);g=c.mean(2,keepdims=True);c=g+(c-g)*sat;c=(c-mid)*con+mid;f=f.copy();f[:,:,:3]=c.clip(0,255);return f
def place(f,x=None,bottom=C-17,shadow=.36,sx=None):
    """Into a cell, feet near the foot of it, with the soft ground shadow of the others."""
    h,w=f.shape[:2];x=(C-w)//2 if x is None else x;y=bottom-h;o=np.zeros((C,C,4),np.float32);o[y:y+h,x:x+w]=f
    if shadow:
        foot=f[int(h*.86):,:,3].max(0);cols=np.where(foot>60)[0];a,b=(cols[0],cols[-1]) if len(cols) else (w//3,2*w//3)
        cx=x+(a+b)/2+6;rw=max((b-a)*.62,w*.2);s=np.zeros((C,C),np.float32);cv2.ellipse(s,(int(cx),bottom-4),(int(rw),max(6,min(13,int(rw*.2)))),0,0,360,1,-1)
        s=cv2.GaussianBlur(s,(0,0),4)*shadow;fa=o[:,:,3]/255;ta=fa+s*(1-fa)
        o[:,:,:3]=(o[:,:,:3]*fa[:,:,None]+np.array([14,24,20])*(s*(1-fa))[:,:,None])/np.maximum(ta,1e-4)[:,:,None];o[:,:,3]=ta*255
    return o.clip(0,255).astype(np.uint8)
def fit(im,w=C-14,h=C-24):
    k=min(w/im.shape[1],h/im.shape[0]);return premul(im,(round(im.shape[1]*k),round(im.shape[0]*k)))
def outline(f,strength=.5):
    """A dark inked edge like the other animals have."""
    a=f[:,:,3];inner=cv2.erode(a,np.ones((3,3),np.uint8));edge=((a-inner)/255).clip(0,1)[:,:,None]*strength;f=f.copy();f[:,:,:3]=f[:,:,:3]*(1-edge)+np.array([18,24,34])*edge;return f
white=(1.18,1.05,1.0)  # paper to white, in BGR
cv2.imwrite(S+'new/52.png',place(outline(tone(fit(trim(load(P+'gull.webp'))),white,1.1,1.2,125))))
cv2.imwrite(S+'new/53.png',place(outline(tone(fit(trim(load(P+'pelican.webp'))),(1.08,1.02,1.0),1.35,1.16)),shadow=.3))
cv2.imwrite(S+'new/63.png',place(outline(tone(fit(trim(load(P+'ibis.webp'))),(.95,.98,1.08),1.25,1.14))))
cv2.imwrite(S+'new/62.png',place(outline(tone(fit(trim(cv2.flip(load(P+'toucan.webp'),1))),(1.12,1.04,1.04),1.3,1.22,100)),shadow=.3))
# boa: the painted snake in a boa's colours, heavier in the body
im=load(S+'cells/48.png').astype(np.float32);b,g,r,a=[im[:,:,i] for i in range(4)]
hsv=cv2.cvtColor(im[:,:,:3].astype(np.uint8),cv2.COLOR_BGR2HSV).astype(np.float32);green=np.clip((g-np.maximum(r*.98,b))/28,0,1)
eye=np.zeros_like(a);cv2.circle(eye,(163,56),17,1,-1);eye=cv2.GaussianBlur(eye,(0,0),2)
lum=(.2*b+.55*g+.25*r)/255;spot=cv2.GaussianBlur((hsv[:,:,0]>54).astype(np.float32)*(lum<.42),(0,0),1.6);spot=np.clip((spot-.35)*2.4,0,1)
ramp=np.array([[10,16,26],[24,52,92],[62,112,164],[120,172,214],[176,214,238]],np.float32);t=np.clip(lum*1.12,0,.999)*4;k=t.astype(int);f=(t-k)[:,:,None];boa=ramp[k]*(1-f)+ramp[np.minimum(k+1,4)]*f
dark=ramp[0]*.6+np.array([22,34,64])*.9*lum[:,:,None]*2.2;boa=boa*(1-spot[:,:,None])+dark*spot[:,:,None]
w=(green*(1-eye*.0))[:,:,None];im[:,:,:3]=im[:,:,:3]*(1-w)+boa*w
im[:,:,1]=np.minimum(im[:,:,1],im[:,:,2]*.93+im[:,:,0]*.02);im[:,:,0]=np.maximum(im[:,:,0],np.minimum(im[:,:,1]*.66,im[:,:,1]-18)*(lum>.4));left=trim(im.clip(0,255).astype(np.uint8));h0,w0=left.shape[:2]
cv2.imwrite(S+'new/49.png',place(tone(premul(left,(C-14,round(h0*(C-14)/w0*.9))),sat=1.05,con=1.08),shadow=.4))
# the finished large sail on its yard
im=load(S+'clean/138.png');m=np.zeros(im.shape[:2],np.uint8);cv2.fillPoly(m,[np.int32([(58,42),(140,42),(160,42),(252,52),(252,70),(228,66),(217,100),(211,150),(216,182),(228,204),(222,206),(180,190),(140,183),(94,183),(78,150),(70,100),(74,66),(58,62)])],255)
im[:,:,3]=np.minimum(im[:,:,3],cv2.GaussianBlur(m,(0,0),.6));cv2.imwrite(S+'new/54.png',place(tone(fit(trim(im)),sat=1.05,con=1.05),shadow=0))
# loose stones: the painted boulders of the shore, without moss and grass
im=load(S+'cells/21.png')
def stone(cx,cy,rx,ry,flip=False,rot=0):
    big=cv2.resize(im,None,fx=4,fy=4,interpolation=cv2.INTER_CUBIC);m=np.zeros(big.shape[:2],np.uint8);t=np.linspace(0,2*np.pi,60);rr=1+.03*np.sin(3*t+cx)+.02*np.sin(5*t)
    cv2.fillPoly(m,[np.int32(np.stack([(cx+rx*rr*np.cos(t))*4,(cy+ry*rr*np.sin(t))*4],1))],255);big[:,:,3]=cv2.GaussianBlur(m,(0,0),2.5)
    c=big[:,:,:3].astype(np.float32);gr=c.mean(2,keepdims=True);green=np.clip((c[:,:,1]-c[:,:,2]*.97)/18,0,1)[:,:,None]
    yy,xx=np.mgrid[0:big.shape[0],0:big.shape[1]];ny=(yy/4-cy)/ry;nx=(xx/4-cx)/rx;shade=(1.04-.42*np.clip(ny,0,1)**2-.16*np.clip(nx,0,1)**2)[:,:,None]
    soft=cv2.GaussianBlur(gr,(0,0),7);c=c*(1-green)+(gr*.35+soft.reshape(gr.shape)*.75)*green;big[:,:,:3]=(c*shade).clip(0,255)
    o=trim(big);o=cv2.flip(o,1) if flip else o
    if rot:
        h,w=o.shape[:2];M=cv2.getRotationMatrix2D((w/2,h/2),rot,1);o=cv2.warpAffine(cv2.copyMakeBorder(o,40,40,40,40,cv2.BORDER_CONSTANT),cv2.getRotationMatrix2D((w/2+40,h/2+40),rot,1),(w+80,h+80));o=trim(o)
    return o
can=np.zeros((900,1200,4),np.float32)
def add(o,x,y,w,warm=1.):
    k=w/o.shape[1];o=premul(o,(w,round(o.shape[0]*k)));o[:,:,:3]*=np.array([1/warm,1,warm]);h=o.shape[0]
    # contact shade on what is already there
    s=np.zeros(can.shape[:2],np.float32);cv2.ellipse(s,(x+w//2+14,y-8),(int(w*.56),int(h*.2)),0,0,360,1,-1);s=cv2.GaussianBlur(s,(0,0),14)*.6;can[:,:,:3]*=1-s[:,:,None]*(can[:,:,3:]>30)
    a=o[:,:,3:]/255;R=can[y-h:y,x:x+w];ta=a+R[:,:,3:]/255*(1-a);R[:,:,:3]=(o[:,:,:3]*a+R[:,:,:3]*R[:,:,3:]/255*(1-a))/np.maximum(ta,1e-3);R[:,:,3:]=ta*255
A=stone(226,243,60,41);B=stone(93,248,54,38);D=stone(181,158,58,52)
add(D,330,560,430,1.0);add(cv2.flip(B,1),650,625,350,1.05);add(A,130,690,430,.99);add(B,500,745,290,1.07);add(cv2.flip(A,1),800,720,200,.96)
cv2.imwrite(S+'new/3.png',place(outline(tone(fit(trim(can.clip(0,255).astype(np.uint8)),250,200),sat=1.0,con=1.12),.45),shadow=.42))
# the giant log: mirrored, thicker, overgrown
im=cv2.flip(load(S+'cells/11.png'),1);f=trim(im);h,w=f.shape[:2];f=premul(f,(C-4,round(h*(C-4)/w*1.12)))
c=f[:,:,:3];gr=c.mean(2,keepdims=True);yy=np.linspace(0,1,f.shape[0])[:,None,None];n=cv2.GaussianBlur(np.random.RandomState(4).rand(*f.shape[:2]).astype(np.float32),(0,0),5);n=((n-n.min())/(n.max()-n.min()))[:,:,None]
moss=np.clip((n-.45)*4,0,1)*np.clip((gr-70)/60,0,1)*np.clip(1.25-yy*1.5,0,1);f[:,:,:3]=(c*(1-moss*.62)+gr*np.array([.30,1.0,.72])*moss*.62)*.9
# its far end broken off, not cut by the edge of the picture
r=np.random.RandomState(7);H=f.shape[0];line=[(26-22*t+r.uniform(-3.5,3.5)*(k%2*2-1),H*.02+H*.42*t) for k,t in enumerate(np.linspace(0,1,17))]
m=np.zeros(f.shape[:2],np.uint8);cv2.fillPoly(m,[np.int32([(-5,-5),(26,-5)]+line+[(-5,H*.46)])],255);m=cv2.GaussianBlur(m,(0,0),.7)
near=cv2.GaussianBlur(m,(0,0),5).astype(np.float32)/255;f[:,:,:3]*=1-.5*near[:,:,None];f[:,:,3]=np.minimum(f[:,:,3],255-m)
cv2.imwrite(S+'new/93.png',place(f,shadow=0))
