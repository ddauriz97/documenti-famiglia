"""Addestra la rete con i file data/*.npz creati da righe.py: python addestra.py minuti"""
import jax,jax.numpy as jnp,numpy as np,optax,glob,time,pickle,sys,os
CH="0123456789ABCDEFGHIJKLMNOPQRSTUVWXYZ<"
NC=38 # 37 = vuoto
# (kh,kw,out,sh,sw,padding verticale)
L=[(3,3,12,1,1,1),(3,3,24,2,2,1),(3,3,40,2,2,1),(3,3,48,1,1,1),(6,3,96,1,1,0),(1,5,96,1,1,0),(1,1,NC,1,1,0)]
def init(k):
    p=[];s=[];c=1
    for i,(a,b,o,*_) in enumerate(L):
        k,q=jax.random.split(k); w=jax.random.normal(q,(a,b,c,o))*np.sqrt(2/(a*b*c)); c=o
        p.append(dict(w=w,g=jnp.ones(o),b=jnp.zeros(o))); s.append(dict(m=jnp.zeros(o),v=jnp.ones(o)))
    p[-1]['w']*=.1
    return p,s
def norm(x): # come nell'app: media e deviazione della striscia
    x=x.astype(jnp.float32); m=x.mean((1,2),keepdims=True); d=x.std((1,2),keepdims=True)
    return (x-m)/(d+8)
def fwd(p,s,x,tr):
    x=x[...,None]; ns=[]
    for i,((a,b,o,sh,sw,pv),q,t) in enumerate(zip(L,p,s)):
        x=jax.lax.conv_general_dilated(x,q['w'],(sh,sw),((pv,pv),(b//2,b//2)),dimension_numbers=('NHWC','HWIO','NHWC'))
        if i<len(L)-1:
            if tr: m=x.mean((0,1,2)); v=x.var((0,1,2)); ns.append(dict(m=.97*t['m']+.03*m,v=.97*t['v']+.03*v))
            else: m,v=t['m'],t['v']; ns.append(t)
            x=jax.nn.relu((x-m)/jnp.sqrt(v+1e-4)*q['g']+q['b'])
        else: x=x+q['b']; ns.append(t)
    return x[:,0],ns
def loss(p,s,x,y):
    lo,ns=fwd(p,s,norm(x),True); n=lo.shape[0]
    return optax.ctc_loss(lo,jnp.zeros(lo.shape[:2]),jnp.maximum(y,0),(y<0).astype(jnp.float32),blank_id=37).mean(),ns
def dec(lo):
    a=np.asarray(lo).argmax(-1); R=[]
    for r in a:
        t='';pr=37
        for k in r:
            if k!=pr and k!=37:t+=CH[k]
            pr=k
        R.append(t)
    return R
def main(minutes):
    V=np.load('data/val.npz'); vt=[''.join(CH[k] for k in r if k>=0) for r in V['y']]
    p,s=init(jax.random.PRNGKey(0))
    T=minutes*60; t0=time.time()
    lr=lambda f: 3e-3*min(1,f*40)*(0.5*(1+np.cos(np.pi*min(1,f))))+1e-5
    op=optax.inject_hyperparams(optax.adamw)(learning_rate=3e-3,weight_decay=1e-4); st=op.init(p)
    @jax.jit
    def step(p,s,st,x,y):
        (l,s),g=jax.value_and_grad(loss,has_aux=True)(p,s,x,y)
        u,st=op.update(g,st,p); return optax.apply_updates(p,u),s,st,l
    ev=jax.jit(lambda p,s,x:fwd(p,s,norm(x),False)[0])
    rs=np.random.RandomState(0); it=0; ls=[]; B=64; D={}
    nxt=60
    while time.time()-t0<T:
        fs=[f for f in sorted(glob.glob('data/tr*.npz')) if f not in D]
        for f in fs:
            try: z=np.load(f); D[f]=(z['x'],z['y'])
            except Exception: pass
        ks=list(D); f=ks[rs.randint(len(ks))]; X,Y=D[f]; ix=rs.permutation(len(X))[:B*100]
        for j in range(0,len(ix),B):
            st.hyperparams['learning_rate']=jnp.float32(lr((time.time()-t0)/T))
            x=X[ix[j:j+B]]
            p,s,st,l=step(p,s,st,x,Y[ix[j:j+B]]); it+=1; ls.append(float(l))
        if time.time()-t0>nxt or time.time()-t0>=T:
            nxt+=90
            R=sum((dec(ev(p,s,V['x'][i:i+500])) for i in range(0,3000,500)),[])
            import difflib
            err=sum(sum(max(b-a,d-c) for o,a,b,c,d in difflib.SequenceMatcher(None,u,v,autojunk=False).get_opcodes() if o!='equal') for u,v in zip(R,vt))
            print(f"{(time.time()-t0)/60:.1f}m it{it} shards{len(D)} loss {np.mean(ls[-300:]):.3f} CER {err/sum(map(len,vt)):.4f} ok {np.mean([u==v for u,v in zip(R,vt)]):.3f}",flush=True)
            pickle.dump(jax.tree.map(np.asarray,(p,s)),open('model.pkl','wb'))
if __name__=='__main__': main(float(sys.argv[1]))
