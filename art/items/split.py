"""Cut the item sheets of an earlier commit into one picture per item."""
import base64,io,subprocess,sys
from PIL import Image
A='native/app/src/main/assets/art/'
def sheet(name):
    raw=subprocess.run(['git','show',f'{sys.argv[1]}:{A}{name}.png.b64'],capture_output=True,check=True,cwd='../..').stdout
    return Image.open(io.BytesIO(base64.b64decode(raw))).convert('RGBA')
cells={'camp':{82:0,10:1,15:2,85:3,34:4,117:5,88:6,50:7,87:8,60:9},'expansion1':{i:i-120 for i in range(120,136)},
 'expansion2':{i:i-136 for i in range(136,144)},'worn1':{i:i-99 for i in range(99,115)},'worn2':{115:0,116:1,118:2,119:3,14:4,45:5,55:6},
 'objects':{21:1,11:12},'fauna':{48:13},'supplies':{91:13}}
for name,items in cells.items():
    b=sheet(name);w,h=b.size
    for i,c in items.items():b.crop((c%4*w//4,c//4*h//4,(c%4+1)*w//4,(c//4+1)*h//4)).save(f'build/cells/{i}.png')
