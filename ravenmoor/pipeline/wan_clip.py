"""Animate one existing episode image with Wan2.1-VACE-1.3B (first-frame conditioned), CPU.
usage: wan_clip.py IMAGE "PROMPT" OUT.mp4 [frames] [steps] [W] [H] [cfg]"""
import sys, time, gc, os, torch, numpy as np, imageio
from PIL import Image
torch.set_num_threads(4)
SP="/tmp/claude-0/-home-user-Montella/4b505905-98cd-55a8-a3f5-38dcbc08f3d7/scratchpad"
img,prompt,out=sys.argv[1:4]
F=int(sys.argv[4]) if len(sys.argv)>4 else 33
STEPS=int(sys.argv[5]) if len(sys.argv)>5 else 20
W=int(sys.argv[6]) if len(sys.argv)>6 else 576
H=int(sys.argv[7]) if len(sys.argv)>7 else 320
CFG=float(sys.argv[8]) if len(sys.argv)>8 else 5.0
MID="Wan-AI/Wan2.1-VACE-1.3B-diffusers"; C=f"{SP}/models/hf"; dt=torch.bfloat16
NEG="blurry, distorted face, deformed, extra limbs, flicker, low quality, static, text, watermark"
from transformers import UMT5EncoderModel, AutoTokenizer
t0=time.time()
tok=AutoTokenizer.from_pretrained(MID,subfolder="tokenizer",cache_dir=C)
te=UMT5EncoderModel.from_pretrained(MID,subfolder="text_encoder",torch_dtype=dt,cache_dir=C)
def enc(s):
    x=tok([s],padding="max_length",max_length=512,truncation=True,return_tensors="pt")
    with torch.no_grad(): e=te(x.input_ids,x.attention_mask).last_hidden_state
    n=int(x.attention_mask.sum()); e=e[:, :n]; e=torch.cat([e,e.new_zeros(1,512-n,e.shape[-1])],1)
    return e
pe=enc(prompt); ne=enc(NEG) if CFG>1 else None
del te; gc.collect(); print("text",round(time.time()-t0),flush=True)
from diffusers import WanVACEPipeline, AutoencoderKLWan
from diffusers.schedulers import UniPCMultistepScheduler
vae=AutoencoderKLWan.from_pretrained(MID,subfolder="vae",torch_dtype=torch.float32,cache_dir=C)
pipe=WanVACEPipeline.from_pretrained(MID,vae=vae,text_encoder=None,tokenizer=None,torch_dtype=dt,cache_dir=C)
pipe.scheduler=UniPCMultistepScheduler.from_config(pipe.scheduler.config,flow_shift=3.0)
first=Image.open(img).convert("RGB").resize((W,H),Image.LANCZOS)
video=[first]+[Image.new("RGB",(W,H),(128,128,128))]*(F-1)
mask=[Image.new("L",(W,H),0)]+[Image.new("L",(W,H),255)]*(F-1)
t1=time.time()
def cb(p,i,t,kw): print("step",i,round(time.time()-t1),flush=True); return kw
res=pipe(video=video,mask=mask,prompt_embeds=pe.to(dt),negative_prompt_embeds=None if ne is None else ne.to(dt),
         height=H,width=W,num_frames=F,num_inference_steps=STEPS,guidance_scale=CFG,
         generator=torch.Generator().manual_seed(42),output_type="np",callback_on_step_end=cb).frames[0]
imageio.mimsave(out,[(f*255).clip(0,255).astype(np.uint8) for f in res],fps=16,quality=9)
print("DONE",round(time.time()-t0),flush=True)
