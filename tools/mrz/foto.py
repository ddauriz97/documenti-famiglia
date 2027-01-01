"""Foto simulate di documenti inventati, con la risposta giusta: python foto.py cartella quante seme"""
import numpy as np,cv2,random,sys,os,datetime
from PIL import Image,ImageDraw,ImageFont
from multiprocessing import Pool
FONT=os.path.join(os.path.dirname(os.path.abspath(__file__)),'OCRB7.ttf')
SN="ROSSI BIANCHI FERRARI ESPOSITO DE<LUCA RUSSO COLOMBO MARINO GRECO CONTI LO<GIUDICE ZANETTI QUATTROCCHI HOXHA NGUYEN WOJCIK BUZZATI".split()
FN="MARIA GIUSEPPE ANNA LUIGI SOFIA MATTEO GIULIA<ANNA FRANCESCO XHESIKA KEVIN ZOE JACOPO BEATRICE QUINTO WALTER".split()
def cd(s): return str(sum((int(c) if c.isdigit() else 0 if c=='<' else ord(c)-55)*[7,3,1][i%3] for i,c in enumerate(s))%10)
def doc(r):
    U="ABCDEFGHIJKLMNOPQRSTUVWXYZ"; D="0123456789"; ch=lambda a,n:''.join(r.choice(a) for _ in range(n))
    sn,fn=r.choice(SN),r.choice(FN); sex=r.choice("MF")
    b=datetime.date(1935,1,1)+datetime.timedelta(r.randint(0,32000)); e=datetime.date(2027,1,1)+datetime.timedelta(r.randint(0,3600))
    bs,es=b.strftime('%y%m%d'),e.strftime('%y%m%d'); p=lambda s,n:(s+'<'*n)[:n]
    if r.random()<.5:
        n='Y'+ch('ABCD',1)+ch(D,7); L=[p('P<ITA'+sn+'<<'+fn,44)]; s=n+cd(n)+'ITA'+bs+cd(bs)+sex+es+cd(es)+'<'*14+'0'; L.append(s+cd(s[:10]+s[13:20]+s[21:43])); k='PASSPORT'
    else:
        n='C'+ch('ABCDEFGH',1)+ch(D,5)+ch(U,2); L=[p(r.choice(['C<ITA','I<ITA'])+n+cd(n),30)]; s=bs+cd(bs)+sex+es+cd(es)+'ITA'+'<'*11; L.append(s+cd(L[0][5:]+s[:7]+s[8:15]+s[18:29])); L.append(p(sn+'<<'+fn,30)); k='CARD'
    t=lambda x:' '.join(w.capitalize() for w in x.split('<'))
    return k,L,'|'.join([k,'IT',t(sn),t(fn),n,str(b),sex,str(e)])
def page(r,rs,k,L):
    S=16 # px/mm
    w,h=(int(125*S),int(88*S)) if k=='PASSPORT' else (int(85.6*S),int(54*S))
    base=np.array([r.randint(205,250) for _ in range(3)],np.float32); im=np.ones((h,w,3),np.float32)*base
    yy,xx=np.mgrid[0:h,0:w].astype(np.float32)
    for _ in range(r.randint(4,16)): # arabeschi
        col=np.array([r.randint(90,220) for _ in range(3)],np.float32); a=r.uniform(20,150);f=r.uniform(.002,.02);ph=r.uniform(0,6)
        for o in range(0,h*2,r.randint(25,90)):
            pts=np.stack([np.arange(0,w,4),o-h/2+a*np.sin(np.arange(0,w,4)*f+ph)],1).astype(np.int32)
            lay=im.copy(); cv2.polylines(lay,[pts],False,col.tolist(),r.randint(1,3),cv2.LINE_AA); im=im*.55+lay*.45 if r.random()<.5 else lay
    P=Image.fromarray(im.clip(0,255).astype(np.uint8)); d=ImageDraw.Draw(P)
    sans=ImageFont.truetype('/usr/share/fonts/truetype/dejavu/DejaVuSans.ttf',int(2.2*S)) if os.path.exists('/usr/share/fonts/truetype/dejavu/DejaVuSans.ttf') else ImageFont.load_default(30)
    for i in range(r.randint(3,8)): d.text((r.uniform(.05,.6)*w,(.05+i*.07)*h),''.join(r.choice("abcdefgh ilmnoprstuvz ABCDEF0123456789/") for _ in range(r.randint(8,36))),font=sans,fill=(40,40,60))
    if r.random()<.5: d.rectangle([w*.04,h*.1,w*.3,h*.55],fill=(120,110,100))
    f=ImageFont.truetype(FONT,200); adv=f.getlength('H'); sc=2.54*S/adv; f=ImageFont.truetype(FONT,int(200*sc*r.uniform(.97,1.03)))
    y0=h-(len(L)*6.35*.72+ (6 if k=='PASSPORT' else 3.4))*S if k=='CARD' else h-(18.5)*S
    lh=(4.6 if k=='CARD' else 6.35)*S; ink=r.randint(10,70)
    nc=len(L[0]) if L else 0; x0=(w-nc*2.54*S)/2 if nc*2.54*S<w else 0
    for i,l in enumerate(L):
        for j,c in enumerate(l): d.text((x0+j*2.54*S,y0+i*lh),c,font=f,fill=(ink,ink,ink+10))
    return np.asarray(P,np.float32)
def make(a):
    seed,out=a; r=random.Random(seed);rs=np.random.RandomState(seed); k,L,ans=doc(r); im=page(r,rs,k,L); h,w=im.shape[:2]
    mode=r.choice(['crop','crop','photo']); M=2000; name=f"{seed:04d}_{mode}"
    if k=='PASSPORT' and r.random()<.5: # pagina curva
        am=r.uniform(.004,.02)*h; gx,gy=np.meshgrid(np.arange(w,dtype=np.float32),np.arange(h,dtype=np.float32)); im=cv2.remap(im,gx,gy+am*np.sin(gx/w*np.pi)*r.choice([1,-1]),cv2.INTER_LINEAR,borderMode=cv2.BORDER_REPLICATE)
    if mode=='crop':
        W=r.randint(1100,2000); H=int(W*h/w); j=.012*W; src=np.float32([[0,0],[w,0],[w,h],[0,h]]); dst=np.float32([[0,0],[W,0],[W,H],[0,H]])+rs.uniform(-j,j,(4,2)).astype(np.float32); bgc=rs.uniform(20,160,3)
    else:
        W,H=r.choice([(2000,1500),(1500,2000)]); q=r.uniform(.62,.93)*min(W/w,H/h)*np.float32([w,h]) if W>H else r.uniform(.8,.96)*min(W/w,H/h)*np.float32([w,h])
        an=np.deg2rad(r.uniform(-9,9)); R=np.float32([[np.cos(an),-np.sin(an)],[np.sin(an),np.cos(an)]]); c=np.float32([[-.5,-.5],[.5,-.5],[.5,.5],[-.5,.5]])*q
        dst=(c@R.T+[W/2,H/2]+rs.uniform(-.02,.02,(4,2))*q).astype(np.float32); src=np.float32([[0,0],[w,0],[w,h],[0,h]]); bgc=rs.uniform(20,200,3)
    T=cv2.getPerspectiveTransform(src,dst); ss=2
    A=np.diag([ss,ss,1.]).astype(np.float64)
    o=cv2.warpPerspective(im,A@T,(W*ss,H*ss),flags=cv2.INTER_AREA,borderValue=tuple(bgc)); o=cv2.resize(o,(W,H),interpolation=cv2.INTER_AREA)
    yy,xx=np.mgrid[0:H,0:W].astype(np.float32)
    o*=(1+r.uniform(-.35,.35)*(xx/W-.5)+r.uniform(-.35,.35)*(yy/H-.5))[...,None]*r.uniform(.5,1.05)
    for _ in range(r.randint(0,2)):
        g=np.exp(-(((xx-r.uniform(0,W))/r.uniform(60,350))**2+((yy-r.uniform(0,H))/r.uniform(40,200))**2))[...,None]*r.uniform(.2,.85); o=o*(1-g)+255*g
    if r.random()<.25: # ombra
        xs=r.uniform(.2,.8)*W; o*=(1-.35/(1+np.exp(-(xx-xs+yy*.3)/8)))[...,None]
    o=cv2.GaussianBlur(o,(0,0),r.uniform(.4,W/2000*3.2))
    if r.random()<.25:
        n=r.randint(3,11);ke=np.zeros((n,n),np.float32);cv2.line(ke,(0,r.randint(0,n-1)),(n-1,r.randint(0,n-1)),1.0);o=cv2.filter2D(o,-1,ke/ke.sum())
    o+=rs.normal(0,r.uniform(1,9),o.shape)
    o=o.clip(0,255).astype(np.uint8); rot=r.choice([0,0,0,1,2,3]); 
    if rot: o=np.rot90(o,rot).copy()
    cv2.imwrite(f'{out}/{name}.jpg',o,[1,r.randint(70,92)]); return f'{name}.jpg\t{ans}'
if __name__=='__main__':
    out,n,s=sys.argv[1],int(sys.argv[2]),int(sys.argv[3]); os.makedirs(out,exist_ok=True)
    with Pool(3) as p: open(out+'/truth.tsv','w').write('\n'.join(p.map(make,[(s+i,out) for i in range(n)])))
