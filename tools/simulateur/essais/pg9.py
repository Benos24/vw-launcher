import sys
from collections import OrderedDict
sec=OrderedDict();h=None;cur=None
for l in open(sys.argv[1],encoding='utf8',errors='replace'):
    l=l.strip().rstrip(',')
    if l.startswith('=='):cur=l[3:];sec[cur]=[]
    elif l.startswith('Flags'):h=l.split(',')
    elif h and cur and l[:1].isdigit():
        v=l.split(',')
        if len(v)>=len(h):sec[cur].append(dict(zip(h,map(int,v))))
for k,R in sec.items():
    R=[r for r in R if r['Flags']==0 and r['FrameCompleted']>r['IntendedVsync']];R.sort(key=lambda r:r['IntendedVsync'])
    if not R:print(k,'rien');continue
    R=[r for r in R if r['IntendedVsync']-R[0]['IntendedVsync']<450e6]
    f=lambda r,a,b:(r[b]-r[a])/1e6
    tot=[f(r,'IntendedVsync','FrameCompleted') for r in R]
    trou=[(b['IntendedVsync']-a['IntendedVsync'])/1e6 for a,b in zip(R,R[1:])]
    print(f"{k}: {len(R)} images, trous>20ms {[round(t) for t in trou if t>20]}, >16ms {sum(t>16.7 for t in tot)}")
    for r,t in sorted(zip(R,tot),key=lambda x:-x[1])[:3]:
        print('   n%d total %.0f | attente %.0f anim+mesure %.0f dessin %.0f sync %.0f envoi %.0f fin %.0f'%(R.index(r),t,f(r,'IntendedVsync','HandleInputStart'),f(r,'HandleInputStart','DrawStart'),f(r,'DrawStart','SyncQueued'),f(r,'SyncQueued','IssueDrawCommandsStart'),f(r,'IssueDrawCommandsStart','SwapBuffers'),f(r,'SwapBuffers','FrameCompleted')))
