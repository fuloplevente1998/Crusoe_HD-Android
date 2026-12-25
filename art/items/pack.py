"""Grade the cleaned cells and write the five item sheets of the game."""
import base64,io,sys,os
from PIL import Image,ImageEnhance
import numpy as np,cv2
HERE=os.path.dirname(os.path.abspath(__file__))+'/';S=HERE+'build/';A=HERE+'../../native/app/src/main/assets/art/'
sheets={'camp':{0:82,1:10,2:15,3:85,4:34,5:117,6:88,7:50,8:87,9:60},'expansion1':{i-120:i for i in range(120,136)},
 'expansion2':{**{i-136:i for i in range(136,144)},8:94,9:52,10:53,11:62,12:63,13:49,14:54,15:3},'worn1':{i-99:i for i in range(99,115)},
 'worn2':{0:115,1:116,2:118,3:119,4:14,5:45,6:55,7:93}}
W=1254
def grade(im,i):
    if i in(82,10,34,117,88,50,87,60,55):sat,con=1.06,1.03
    elif 99<=i<=119 or i in(14,45):sat,con,=1.22,1.08
    else:sat,con=1.18,1.07
    a=im.getchannel('A');c=np.asarray(im.convert('RGB')).astype(np.float32);g=c.mean(2,keepdims=True);c=g+(c-g)*sat;c=(c-104)*con+(108 if 99<=i<=119 or i in(14,45) else 106)
    o=Image.fromarray(c.clip(0,255).astype(np.uint8));o.putalpha(a);return o
out=sys.argv[1] if len(sys.argv)>1 else A
for name,cells in sheets.items():
    sheet=Image.new('RGBA',(W,W),(0,0,0,0))
    for c,i in cells.items():
        x0,y0,x1,y1=c%4*W//4,c//4*W//4,(c%4+1)*W//4,(c//4+1)*W//4
        if os.path.exists(S+f'new/{i}.png'):im=ImageEnhance.Brightness(Image.open(S+f'new/{i}.png').convert('RGBA')).enhance(1.16 if i==94 else 1)
        else:im=grade(Image.open(S+f'clean/{i}.png').convert('RGBA'),i)
        if im.size!=(x1-x0,y1-y0):im=im.resize((x1-x0,y1-y0),Image.LANCZOS) if max(abs(im.width-x1+x0),abs(im.height-y1+y0))>1 else im.crop((0,0,x1-x0,y1-y0))
        # nothing may touch the border, or a neighbour shows at the edge
        p=np.asarray(im).copy();p[0,:,3]=p[-1,:,3]=0;p[:,0,3]=p[:,-1,3]=0;p[p[:,:,3]==0]=0;sheet.paste(Image.fromarray(p),(x0,y0))
    sheet.save(out+name+'.webp',quality=92,alpha_quality=95,method=6,exact=False);print(name,os.path.getsize(out+name+'.webp')//1024,'KB')
