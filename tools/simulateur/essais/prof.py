# lit un profil d'Android (am profile --sampling) : sur le fil principal, les moments longs et qui les prend
import sys,struct
d=open(sys.argv[1],'rb').read(); e=d.index(b'*end\n')+5; M={};T={};mode=''
for l in d[:e].decode('utf8','replace').split('\n'):
    if l.startswith('*'): mode=l[1:];continue
    p=l.split('\t')
    if mode=='threads' and len(p)>1: T[int(p[0])]=p[1]
    if mode=='methods' and len(p)>3: M[int(p[0],16)]=p[1].split('.')[-1]+'.'+p[2]
b=d[e:]; assert b[:4]==b'SLOW'; v,off=struct.unpack_from('<HH',b,4); rs=struct.unpack_from('<H',b,16)[0] if v>=3 else 10
main=[k for k,n in T.items() if n=='main'][0]; st=[]; out={}; seg=[]
for o in range(off,len(b)-rs+1,rs):
    t,m=struct.unpack_from('<HI',b,o); w=struct.unpack_from('<I',b,o+rs-4)[0]
    if t!=main: continue
    a=m&3; n=M.get(m&~3,'?')
    if a==0: st.append((n,w))
    elif st:
        n,s=st.pop(); seg.append((s,w-s,len(st),n))
for s,l,dep,n in sorted(x for x in seg if x[1]>=int(sys.argv[2])*1000):
    print(f"{s/1000:7.0f} ms {l/1000:5.0f} {'  '*min(dep,40)}{n}")
