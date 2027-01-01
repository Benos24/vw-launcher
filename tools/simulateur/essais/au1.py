# par animation : images, plus grand trou, images longues. Toutes nos fenetres ensemble
import sys
cur=None;h=None;S={}
for l in open(sys.argv[1],encoding='utf8',errors='replace'):
    l=l.strip().rstrip(',')
    if l.startswith('=='): cur=l[3:];S[cur]=[]
    elif l.startswith('Flags'): h=l.split(',')
    elif h and cur and l[:1].isdigit():
        v=l.split(',')
        if len(v)>=len(h): S[cur].append(dict(zip(h,map(int,v))))
    elif l.startswith('erreurs'): print(l)
for k,R in S.items():
    R=[r for r in R if r['FrameCompleted']>r['IntendedVsync']>0]
    if not R: print(k,'aucune image');continue
    V=sorted({r['IntendedVsync'] for r in R}); g=[(b-a)/1e6 for a,b in zip(V,V[1:])]
    T=sorted(((r['FrameCompleted']-r['IntendedVsync'])/1e6 for r in R),reverse=True)
    ui=max((r['SyncQueued']-r['HandleInputStart'])/1e6 for r in R)
    big=[(round((a-V[0])/1e6),round(x)) for a,x in zip(V,g) if x>25]
    print(f"{k:16} {len(V):3} im. | >33ms {sum(t>33 for t in T):2} | pire {T[0]:4.0f} | dessin max {ui:3.0f} | trous (quand,duree) {big[:8]}")
