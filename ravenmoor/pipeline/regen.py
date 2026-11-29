import torch, sys, os
sys.path.insert(0, os.path.dirname(__file__))
from prompts import PROMPTS, STYLE, A, T
from diffusers import AutoPipelineForText2Image
torch.set_num_threads(4)
SP="/tmp/claude-0/-home-user-Montella/4b505905-98cd-55a8-a3f5-38dcbc08f3d7/scratchpad"
pipe=AutoPipelineForText2Image.from_pretrained("stabilityai/sdxl-turbo",torch_dtype=torch.bfloat16,variant="fp16",cache_dir=f"{SP}/models/hf")
over={(7,0):"close-up portrait, exactly one person, "+T+", walking through a torchlit gothic courtyard at night"+STYLE,(40,0):"close-up of a young woman's hand reaching toward shards of broken glass on a dark stone floor, moonlight"+STYLE,(63,0):"an ancient handwritten book page with an ink illustration of a mysterious girl with glowing silver veins, candlelight"+STYLE,
      (63,1):"a stormy night sea seen through a tall gothic tower window, rain on glass, candle on the sill"+STYLE}
for key in sys.argv[1:]:
    g,j=map(int,key.split("_"))
    p=over.get((g,j)) or ("close-up portrait, exactly one person, "+PROMPTS[g][j])
    pipe(prompt=p,num_inference_steps=3,guidance_scale=0.0,width=1024,height=576,generator=torch.Generator().manual_seed(7777+g*10+j)).images[0].save(f"{SP}/imgs/img_{g:02d}_{j}.png")
    print("ok",key,flush=True)
