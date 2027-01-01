"""Righe di testo OCR-B inventate per addestrare la rete: python righe.py uscita.npz quante seme"""
import numpy as np, cv2, random, sys, os
from PIL import Image, ImageDraw, ImageFont
from multiprocessing import Pool
CH="0123456789ABCDEFGHIJKLMNOPQRSTUVWXYZ<"
H,W,P=24,384,16
HERE=os.path.dirname(os.path.abspath(__file__))
FONT=os.path.join(HERE,'OCRB7.ttf')
SCANLINE=os.path.join(HERE,'scanline.ttf') # facoltativo: un secondo disegno del carattere
FONTS=None
def fonts():
    global FONTS
    if FONTS is None:
        FONTS=[ImageFont.truetype(FONT,s) for s in (60,)]
        FONTS.append(ImageFont.truetype(SCANLINE,60) if os.path.exists(SCANLINE) else FONTS[0])
    return FONTS
def text(r,n):
    k=r.random()
    if k<.35: return ''.join(r.choice(CH) for _ in range(n))
    if k<.55: return ''.join(r.choice("0123456789") if r.random()<.75 else r.choice("<<<ABCDEFGHIJKLMNOPQRSTUVWXYZ") for _ in range(n))
    s=''
    while len(s)<n:
        s+=''.join(r.choice("ABCDEFGHIJKLMNOPQRSTUVWXYZ") for _ in range(r.randint(1,10)))
        s+='<'*(r.choice([1,1,2,2,3,8,20]))
    o=r.randint(0,len(s)-n); return s[o:o+n]
def sample(seed):
    r=random.Random(seed); rs=np.random.RandomState(seed%(2**32))
    f=fonts()[0 if r.random()<.75 else 1]
    n=r.randint(12,22) if r.random()<.9 else r.randint(3,11)
    t=text(r,n)
    S=3 # lavoro a 3x
    pitch=P*S*r.uniform(.86,1.16); ch=pitch*r.uniform(.88,1.2)
    w,h=W*S,H*S
    img=np.zeros((h*3,w),np.float32) # inchiostro 0..1
    adv=f.getlength('H'); bb=f.getbbox('H'); cap=bb[3]-bb[1]
    x0=r.uniform(-.1,1)*pitch if r.random()<.6 else r.uniform(0,max(1,w-pitch*n))
    x0=max(0,min(x0,w-pitch*n-1)) if pitch*n<w else 0
    n=min(n,int((w-x0)/pitch)); t=t[:n]
    yc=h*1.5+r.uniform(-.1,.1)*h
    def line(tt,yy,xs):
        L=Image.new('L',(int(adv*len(tt))+20,110),0); d=ImageDraw.Draw(L)
        for i,c in enumerate(tt): d.text((10+i*adv+rs.uniform(-.02,.02)*adv,20),c,font=f,fill=255)
        a=np.asarray(L,np.float32)/255
        sx=pitch/adv; sy=ch/cap*.95
        M=np.float32([[sx,0,xs-10*sx],[0,sy,yy-(20+bb[1]+cap/2)*sy]])
        return cv2.warpAffine(a,M,(w,h*3),flags=cv2.INTER_AREA if sx<1 else cv2.INTER_LINEAR)
    img=line(t,yc,x0)
    sp=pitch*r.uniform(1.5,2.1)
    if r.random()<.6: img=np.maximum(img,line(text(r,n),yc-sp,x0))
    if r.random()<.6: img=np.maximum(img,line(text(r,n),yc+sp,x0))
    # spessore
    k=r.random()
    if k<.2: img=cv2.dilate(img,np.ones((r.choice([2,3]),r.choice([2,3])),np.uint8))
    elif k<.35: img=cv2.erode(img,np.ones((2,2),np.uint8))
    # inclinazione residua, prospettiva e curva
    src=np.float32([[0,h],[w,h],[w,2*h],[0,2*h]]); j=h*.07
    dst=src+rs.uniform(-j,j,(4,2)).astype(np.float32)
    img=cv2.warpPerspective(img,cv2.getPerspectiveTransform(src,dst),(w,h*3))
    img=img[h:2*h]
    # sfondo
    bg=np.full((h,w),r.uniform(.55,1),np.float32)
    yy,xx=np.mgrid[0:h,0:w].astype(np.float32)
    bg+=r.uniform(-.18,.18)*(xx/w-.5)+r.uniform(-.1,.1)*(yy/h-.5)
    if r.random()<.5:
        for _ in range(r.randint(1,6)):
            am=r.uniform(5,60);fr=r.uniform(.004,.05);ph=r.uniform(0,6);y=r.uniform(-20,h+20)+am*np.sin(np.arange(w)*fr+ph)
            pts=np.stack([np.arange(w),y],1).astype(np.int32)
            lay=np.zeros((h,w),np.float32);cv2.polylines(lay,[pts],False,1.0,r.randint(1,4),cv2.LINE_AA);bg-=lay*r.uniform(.03,.25)
    if r.random()<.4:
        tx=cv2.resize(rs.normal(0,1,(r.randint(3,h//2),r.randint(8,w//4))).astype(np.float32),(w,h),interpolation=cv2.INTER_CUBIC);bg+=tx*r.uniform(.01,.06)
    if r.random()<.12: # bordo della tessera o dito
        xb=int(x0+pitch*n+r.uniform(.3,2)*pitch)
        if xb<w: bg[:,xb:]-=r.uniform(.2,.6)
    if r.random()<.1 and x0>pitch*.5: bg[:,:int(x0-pitch*.4)]-=r.uniform(.2,.6)
    ink=r.uniform(.3,.95)
    im=bg*(1-img*ink)
    if r.random()<.15: # riflesso
        cx,cy=r.uniform(0,w),r.uniform(0,h); g=np.exp(-(((xx-cx)/r.uniform(40,200))**2+((yy-cy)/r.uniform(20,80))**2)); im=im+g*r.uniform(.1,.5)*(1-im)
    # sfocatura
    b=r.random()
    if b<.75: im=cv2.GaussianBlur(im,(0,0),r.uniform(.5,S*1.35))
    if b>.8:
        q=r.randint(3,11);ker=np.zeros((q,q),np.float32);cv2.line(ker,(0,r.randint(0,q-1)),(q-1,r.randint(0,q-1)),1.0);ker/=ker.sum();im=cv2.filter2D(im,-1,ker)
    low=r.uniform(.55,1) if r.random()<.35 else 1
    im=cv2.resize(im,(max(8,int(W*low*1.0)),max(8,int(H*low))),interpolation=cv2.INTER_AREA)
    if r.random()<.5: im=im+rs.normal(0,r.uniform(.005,.05),im.shape).astype(np.float32)
    im8=np.clip(im*255,0,255).astype(np.uint8)
    if r.random()<.4: im8=cv2.imdecode(cv2.imencode('.jpg',im8,[1,r.randint(35,90)])[1],0)
    if im8.shape!=(H,W): im8=cv2.resize(im8,(W,H),interpolation=cv2.INTER_LINEAR)
    lab=np.full(24,-1,np.int8); lab[:len(t)]=[CH.index(c) for c in t]
    return im8,lab
if __name__=='__main__':
    out,n,seed=sys.argv[1],int(sys.argv[2]),int(sys.argv[3])
    with Pool(4) as p: R=p.map(sample,range(seed,seed+n),chunksize=500)
    np.savez(out,x=np.stack([a for a,_ in R]),y=np.stack([b for _,b in R]))
