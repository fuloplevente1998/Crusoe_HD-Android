# Remove small detached foreign fragments from expansion1 atlas cells
# (neighbour sprite pieces far from the main component).
import base64, io
from PIL import Image
import numpy as np
from scipy import ndimage
import os
path=os.path.join(os.path.dirname(__file__),"../app/src/main/assets/art/expansion1.png.b64")
im=Image.open(io.BytesIO(base64.b64decode(open(path,"rb").read()))).convert("RGBA")
arr=np.array(im); cw=im.width//4
removed=[]
for cell in range(16):
    x,y=(cell%4)*cw,(cell//4)*cw
    c=arr[y:y+cw,x:x+cw]
    mask=c[:,:,3]>10
    lab,n=ndimage.label(mask)
    if n<=1: continue
    sizes=ndimage.sum(mask,lab,range(1,n+1))
    main=int(np.argmax(sizes))+1
    for i,s in enumerate(sizes,1):
        if i!=main and s<1200:
            # distance from main bbox
            ys,xs=np.where(lab==i); mys,mxs=np.where(lab==main)
            dx=max(mxs.min()-xs.max(),xs.min()-mxs.max(),0)
            dy=max(mys.min()-ys.max(),ys.min()-mys.max(),0)
            if dx+dy>8:  # detached far fragment = foreign
                c[lab==i]=0
                removed.append((cell,int(s),int(dx),int(dy)))
print("removed",removed)
out=io.BytesIO(); Image.fromarray(arr).save(out,"PNG",optimize=True)
open(path,"wb").write(base64.encodebytes(out.getvalue()))
print("written",len(out.getvalue()))
