"""Animate every episode image with Wan2.1-VACE-1.3B (first frame = episode image). Resumable."""
import os, sys, time, gc, glob, torch, numpy as np, imageio
from PIL import Image
sys.path.insert(0, os.path.dirname(__file__))
from prompts import P
torch.set_num_threads(4)
SP="/tmp/claude-0/-home-user-Montella/4b505905-98cd-55a8-a3f5-38dcbc08f3d7/scratchpad"
OUT=f"{SP}/wan"; os.makedirs(OUT,exist_ok=True)
MID="Wan-AI/Wan2.1-VACE-1.3B-diffusers"; C=f"{SP}/models/hf"; dt=torch.bfloat16
F,STEPS,W,H,CFG=33,20,576,320,5.0
MOTION=", subtle natural movement, slow cinematic camera push-in, flickering candlelight, hair and clothes moving gently, dark fantasy film, film grain"
NEG="blurry, distorted face, deformed, extra limbs, flicker, low quality, static, text, watermark, morphing"
jobs=[]
for g,ps in enumerate(P):
    for j,p in enumerate(ps):
        img=f"{SP}/imgs/img_{g:02d}_{j}.png"
        if os.path.exists(img): jobs.append((f"{g:02d}_{j}",img,p.replace("solo, a single person alone in frame, ","")+MOTION))
emb_f=f"{OUT}/embeds.pt"
if not os.path.exists(emb_f):
    from transformers import UMT5EncoderModel, AutoTokenizer
    tok=AutoTokenizer.from_pretrained(MID,subfolder="tokenizer",cache_dir=C)
    te=UMT5EncoderModel.from_pretrained(MID,subfolder="text_encoder",torch_dtype=dt,cache_dir=C)
    def enc(s):
        x=tok([s],padding="max_length",max_length=512,truncation=True,return_tensors="pt")
        with torch.no_grad(): e=te(x.input_ids,x.attention_mask).last_hidden_state
        n=int(x.attention_mask.sum()); return torch.cat([e[:,:n],e.new_zeros(1,512-n,e.shape[-1])],1)
    E={k:enc(p) for k,_,p in jobs}; E["__neg__"]=enc(NEG)
    torch.save(E,emb_f); del te; gc.collect(); print("embeds saved",flush=True)
E=torch.load(emb_f)
from diffusers import WanVACEPipeline, AutoencoderKLWan
from diffusers.schedulers import UniPCMultistepScheduler
vae=AutoencoderKLWan.from_pretrained(MID,subfolder="vae",torch_dtype=torch.float32,cache_dir=C)
pipe=WanVACEPipeline.from_pretrained(MID,vae=vae,text_encoder=None,tokenizer=None,torch_dtype=dt,cache_dir=C)
pipe.scheduler=UniPCMultistepScheduler.from_config(pipe.scheduler.config,flow_shift=3.0)
gray=Image.new("RGB",(W,H),(128,128,128)); m0=Image.new("L",(W,H),0); m1=Image.new("L",(W,H),255)
done=0
for k,img,p in jobs:
    out=f"{OUT}/wan_{k}.mp4"
    if os.path.exists(out): continue
    t=time.time()
    first=Image.open(img).convert("RGB").resize((W,H),Image.LANCZOS)
    fr=pipe(video=[first]+[gray]*(F-1),mask=[m0]+[m1]*(F-1),prompt_embeds=E[k],negative_prompt_embeds=E["__neg__"],
            height=H,width=W,num_frames=F,num_inference_steps=STEPS,guidance_scale=CFG,
            generator=torch.Generator().manual_seed(42),output_type="np").frames[0]
    imageio.mimsave(out+".tmp.mp4",[(f*255).clip(0,255).astype(np.uint8) for f in fr],fps=16,quality=9)
    os.replace(out+".tmp.mp4",out); done+=1
    left=sum(not os.path.exists(f"{OUT}/wan_{x}.mp4") for x,_,_ in jobs)
    print(f"clip {k} {round(time.time()-t)}s, {left} left",flush=True)
print("ALL DONE",flush=True)
