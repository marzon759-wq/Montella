import torch, os, sys, time
sys.path.insert(0, os.path.dirname(__file__))
from prompts import PROMPTS
from diffusers import AutoPipelineForText2Image
torch.set_num_threads(4)
SP="/tmp/claude-0/-home-user-Montella/4b505905-98cd-55a8-a3f5-38dcbc08f3d7/scratchpad"
out=f"{SP}/imgs"; os.makedirs(out,exist_ok=True)
pipe=AutoPipelineForText2Image.from_pretrained("stabilityai/sdxl-turbo",torch_dtype=torch.bfloat16,variant="fp16",cache_dir=f"{SP}/models/hf")
pipe.enable_attention_slicing()
n=0
for g,ps in enumerate(PROMPTS):
    for j,p in enumerate(ps):
        f=f"{out}/img_{g:02d}_{j}.png"
        if os.path.exists(f): continue
        t=time.time()
        gen=torch.Generator().manual_seed(1000+g*10+j)
        pipe(prompt=p,num_inference_steps=3,guidance_scale=0.0,width=1024,height=576,generator=gen).images[0].save(f)
        n+=1; print(g,j,round(time.time()-t,1),flush=True)
print("DONE",flush=True)
