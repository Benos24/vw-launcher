import sys,re
pid=sys.argv[2]; lim=float(sys.argv[3]); st={}; t0=None
rx=re.compile(r'^\s*(.+?)-(\d+)\s+(?:\(\s*([\d-]+)\)\s+)?\[\d+\]\s+\S+\s+([\d.]+): tracing_mark_write: (.*)$')
for l in open(sys.argv[1],encoding='utf8',errors='replace'):
    m=rx.match(l)
    if not m: continue
    n,tid,tg,t,x=m.groups(); t=float(t)*1000
    if x.startswith('T '): t0=t; print('####',x[2:]); continue
    if x.startswith('B|'):
        p=x.split('|',2); st.setdefault(tid,[]).append((t,p[2] if len(p)>2 else '',p[1],n))
    elif x[:1]=='E' and st.get(tid):
        s,name,p,n=st[tid].pop()
        if p==pid and t-s>=lim and t0 and s>=t0: print(f"{s-t0:6.0f} {t-s:5.0f}ms {n[:14]:14} {'  '*len(st[tid])}{name[:90]}")
