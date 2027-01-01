"""Scrive i pesi per l'app, un byte ciascuno: python esporta.py model.pkl ../../app/src/main/assets/mrz.bin"""
import pickle,numpy as np,struct,sys
import addestra
p,s=pickle.load(open(sys.argv[1],'rb')); out=open(sys.argv[2],'wb')
out.write(struct.pack('>IB',0x4D525A31,len(p))); c=1
for (a,b,o,sh,sw,pv),q,t in zip(addestra.L,p,s):
    w=np.array(q['w'],np.float64); bias=np.array(q['b'],np.float64)
    if o!=addestra.NC:
        k=np.array(q['g'])/np.sqrt(np.array(t['v'])+1e-4); w=w*k; bias=bias-np.array(t['m'])*k
    w=w.transpose(3,2,0,1).reshape(o,-1) # uscita, ingresso, riga, colonna
    sc=np.abs(w).max(1)/127; sc[sc==0]=1
    out.write(bytes([a,b,c,o,sh,sw,pv])+sc.astype('>f4').tobytes()+bias.astype('>f4').tobytes()+np.round(w/sc[:,None]).astype(np.int8).tobytes()); c=o
out.close()
