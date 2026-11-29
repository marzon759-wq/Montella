import json, os, re, subprocess, sys, glob, math
SP="/tmp/claude-0/-home-user-Montella/4b505905-98cd-55a8-a3f5-38dcbc08f3d7/scratchpad"
IMG=f"{SP}/imgs"; CL=f"{SP}/"+("clips_wan" if os.environ.get("USE_WAN") else "clips"); os.makedirs(CL,exist_ok=True)
FONTS=f"{SP}/fonts"; FPS=25; INTRO=6.0; OUTRO=8.0
groups=json.load(open(f"{SP}/groups.json")); segs=json.load(open(f"{SP}/segments.json"))
import soundfile as sf
info=sf.info(f"{SP}/narration.wav"); NARR=info.duration
TOTAL=INTRO+NARR+OUTRO
def run(c): subprocess.run(c,check=True)
moves=[("in",0.5,0.5),("out",0.5,0.5),("in",0.3,0.5),("in",0.7,0.5),("out",0.5,0.4),("in",0.5,0.35)]
WAN=f"{SP}/wan"
def wan_clip(img,d,idx,out):
    k=os.path.basename(img)[4:-4]; src=f"{WAN}/wan_{k}.mp4"
    if not os.path.exists(src): return False
    n=max(2,int(round(d*FPS))); slow=min(2.0,max(1.0,d/2.1)); mot=min(n,int(2.06*slow*FPS))
    tmp=f"{CL}/w{idx:03d}"
    run(["ffmpeg","-loglevel","error","-y","-i",src,"-vf",f"scale=1920:1080:flags=lanczos,unsharp=5:5:0.5,setpts={slow}*PTS,minterpolate=fps={FPS}:mi_mode=mci,format=yuv420p",
         "-frames:v",str(mot),"-c:v","libx264","-preset","veryfast","-crf","19","-an",tmp+"_a.mp4"])
    parts=[tmp+"_a.mp4"]
    rest=n-mot
    if rest>0:
        run(["ffmpeg","-loglevel","error","-y","-sseof","-0.1","-i",src,"-frames:v","1","-update","1",tmp+"_last.png"])
        z=f"(1.0+0.08*on/{rest})"
        run(["ffmpeg","-loglevel","error","-y","-loop","1","-i",tmp+"_last.png","-vf",
             f"scale=3840:2160:flags=lanczos,zoompan=z='{z}':x='(iw-iw/zoom)/2':y='(ih-ih/zoom)/2':d={rest}:s=1920x1080:fps={FPS},unsharp=5:5:0.5,format=yuv420p",
             "-frames:v",str(rest),"-c:v","libx264","-preset","veryfast","-crf","19",tmp+"_b.mp4"])
        parts.append(tmp+"_b.mp4")
    open(tmp+".txt","w").write("".join(f"file '{p}'\n" for p in parts))
    run(["ffmpeg","-loglevel","error","-y","-f","concat","-safe","0","-i",tmp+".txt","-vf",
         f"tpad=stop_mode=clone:stop_duration=2,fade=t=in:st=0:d=0.3,fade=t=out:st={max(0,n/FPS-0.3):.3f}:d=0.3,format=yuv420p","-frames:v",str(n),
         "-c:v","libx264","-preset","veryfast","-crf","19","-r",str(FPS),out])
    return True
def clip(img,d,idx,out):
    if os.path.exists(out): return
    if os.environ.get("USE_WAN") and wan_clip(img,d,idx,out): return
    n=max(2,int(round(d*FPS))); kind,fx,fy=moves[idx%len(moves)]
    z0,z1=(1.0,1.15) if kind=="in" else (1.15,1.0)
    z=f"({z0}+({z1}-{z0})*on/{n})"
    x=f"(iw-iw/zoom)*{fx}"; y=f"(ih-ih/zoom)*{fy}"
    vf=(f"scale=3840:2160,zoompan=z='{z}':x='{x}':y='{y}':d={n}:s=1920x1080:fps={FPS},"
        f"tpad=stop_mode=clone:stop_duration=2,fade=t=in:st=0:d=0.3,fade=t=out:st={max(0,n/FPS-0.3):.3f}:d=0.3,format=yuv420p")
    run(["ffmpeg","-loglevel","error","-y","-loop","1","-i",img,"-vf",vf,"-frames:v",str(n),"-c:v","libx264","-preset","veryfast","-crf","19","-r",str(FPS),out])
# timeline
items=[]  # (img, duration)
items.append((f"{IMG}/img_02_0.png",INTRO))
starts=[g["start"] for g in groups]+[NARR]
for g in range(len(groups)):
    a=starts[g]; b=starts[g+1]; imgs=sorted(glob.glob(f"{IMG}/img_{g:02d}_*.png"))
    if not imgs: raise SystemExit(f"missing images for group {g}")
    k=len(imgs); 
    for j,im in enumerate(imgs): items.append((im,(b-a)/k))
items.append((f"{IMG}/img_71_0.png",OUTRO))
# fix rounding drift: frames
lst=open(f"{CL}/list.txt","w"); acc=0.0; acc_frames=0
for i,(im,d) in enumerate(items):
    acc+=d; target=int(round(acc*FPS)); nf=target-acc_frames; acc_frames=target
    out=f"{CL}/c{i:03d}.mp4"; clip(im,nf/FPS,i,out); lst.write(f"file '{out}'\n"); print("clip",i,len(items),flush=True)
lst.close()
run(["ffmpeg","-loglevel","error","-y","-f","concat","-safe","0","-i",f"{CL}/list.txt","-c","copy",f"{CL}/video_raw.mp4"])
# subtitles (ASS)
def ts(s):
    h=int(s//3600); m=int(s%3600//60); sec=s%60; return f"{h}:{m:02d}:{sec:05.2f}"
def chunks(text):
    parts=re.split(r'(?<=[.!?])\s+',text); out=[]
    for p in parts:
        while len(p)>78:
            cut=p.rfind(", ",0,78); cut = cut+1 if cut>25 else p.rfind(" ",0,78)
            out.append(p[:cut].strip()); p=p[cut:].strip()
        if p: out.append(p)
    return out
ass=["[Script Info]","ScriptType: v4.00+","PlayResX: 1920","PlayResY: 1080","",
"[V4+ Styles]","Format: Name, Fontname, Fontsize, PrimaryColour, SecondaryColour, OutlineColour, BackColour, Bold, Italic, Underline, StrikeOut, ScaleX, ScaleY, Spacing, Angle, BorderStyle, Outline, Shadow, Alignment, MarginL, MarginR, MarginV, Encoding",
"Style: Sub,EB Garamond,58,&H00F2F2F2,&H000000FF,&H00000000,&H64000000,1,0,0,0,100,100,0,0,1,3,1,2,160,160,70,1",
"Style: Title,Cinzel,150,&H00F0F0F5,&H000000FF,&H00000000,&H00000000,1,0,0,0,100,100,12,0,1,3,2,5,0,0,0,1",
"Style: Sub2,Cinzel,52,&H00C8D0DC,&H000000FF,&H00000000,&H00000000,0,0,0,0,100,100,6,0,1,2,1,5,0,0,0,1",
"","[Events]","Format: Layer, Start, End, Style, Name, MarginL, MarginR, MarginV, Effect, Text"]
for s in segs:
    cs=chunks(s["text"]); tot=sum(len(c) for c in cs); t=INTRO+s["start"]; span=s["end"]-s["start"]
    for c in cs:
        d=span*len(c)/tot; ass.append(f"Dialogue: 0,{ts(t)},{ts(t+d)},Sub,,0,0,0,,{c}"); t+=d
ass.append(f"Dialogue: 1,{ts(0.6)},{ts(INTRO-0.2)},Title,,0,0,0,,{{\\fad(900,500)}}RAVENMOOR")
ass.append(f"Dialogue: 1,{ts(1.6)},{ts(INTRO-0.2)},Sub2,,0,0,0,,{{\\fad(900,500)\\pos(960,660)}}EPISODE 1  ·  SILVER BLOOD")
e=INTRO+NARR
ass.append(f"Dialogue: 1,{ts(e+0.8)},{ts(TOTAL-0.3)},Sub2,,0,0,0,,{{\\fad(900,900)\\fs70}}To be continued...")
ass.append(f"Dialogue: 1,{ts(e+2.5)},{ts(TOTAL-0.3)},Title,,0,0,0,,{{\\fad(900,900)\\fs110\\pos(960,640)}}RAVENMOOR")
open(f"{SP}/subs.ass","w").write("\n".join(ass)+"\n")
# music
run([sys.executable,os.path.join(os.path.dirname(__file__),"make_music.py"),str(TOTAL+1),f"{SP}/music.wav"])
# final
I=INTRO; vol=f"if(lt(t,{I}),0.9,if(gt(t,{I+NARR}),0.9,0.22))"
fc=(f"[0:v]ass={SP}/subs.ass:fontsdir={FONTS}[v];"
    f"[1:a]adelay={int(I*1000)}|{int(I*1000)},apad[n];"
    f"[2:a]volume='{vol}':eval=frame[m];"
    f"[n][m]amix=inputs=2:duration=longest:normalize=0,atrim=0:{TOTAL:.3f},loudnorm=I=-15:TP=-1.5:LRA=11[a]")
run(["ffmpeg","-loglevel","error","-y","-i",f"{CL}/video_raw.mp4","-i",f"{SP}/narration.wav","-i",f"{SP}/music.wav",
     "-filter_complex",fc,"-map","[v]","-map","[a]","-c:v","libx264","-preset","veryfast","-crf","20","-pix_fmt","yuv420p",
     "-c:a","aac","-b:a","192k","-ar","48000","-movflags","+faststart",sys.argv[1] if len(sys.argv)>1 else f"{SP}/final.mp4"])
print("FINAL DONE",TOTAL)
