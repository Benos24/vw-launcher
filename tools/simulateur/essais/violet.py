# violet.py film.mp4... : combien d'images montrent la fenetre d'origine (violet B000D0 du faux boitier) et quand
import subprocess,sys
F=r'C:\Program Files\MediaHuman\YouTube to MP3 Converter\ffmpeg\ffmpeg.exe'; W,H=320,180
for f in sys.argv[1:]:
    d=subprocess.run([F,'-v','error','-i',f,'-vf',f'scale={W}:{H}:flags=neighbor','-vsync','0','-f','rawvideo','-pix_fmt','rgb24','-'],capture_output=True).stdout; n=len(d)//(W*H*3); o=[]
    for i in range(n):
        b=d[i*W*H*3:(i+1)*W*H*3]; k=sum(1 for r,g,u in zip(b[0::3],b[1::3],b[2::3]) if 140<r<200 and g<45 and 170<u<235)
        if k>25: o.append((i,k))
    print(f.replace('\\','/').split('/')[-1],n,'images, violet sur',len(o),o[:6])
