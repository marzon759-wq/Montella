import sys,os; sys.path.insert(0,os.path.dirname(os.path.abspath(__file__)))
from carlib import *
OUT=os.path.join(os.path.dirname(os.path.abspath(__file__)),'../game/assets/cars'); os.makedirs(OUT,exist_ok=True)
S=lambda y,z:(y,z)
def arc(cy,cz,r,a0,a1,n=12): return [(cy+r*math.cos(math.radians(a0+(a1-a0)*i/n)),cz+r*math.sin(math.radians(a0+(a1-a0)*i/n))) for i in range(n+1)]

CARS={}
# ------------------------------------------------------------------ Falco: mid-engine hypercar
CARS['falco']=dict(
 paint=(.88,.42,.01), sharp=.75, wheels=dict(yf=1.36,yr=-1.30,R=.345,Rr=.36,W=.27,Wr=.33,rim=.272,rimr=.284,style='split',track=.865,trackr=.845),arch=.374,archr=.390,carve=[(.80,-.95,.46,.60,.16,.045)],
 body=[(2.30,.17,.60,.68,.30,.60,.400,.41),(2.24,.13,.80,.86,.32,.76,.44,.455),(2.10,.115,.90,.95,.34,.85,.50,.51),(1.80,.11,.93,.985,.40,.90,.705,.60),(1.36,.11,.93,1.0,.44,.92,.795,.665),(.95,.11,.90,.985,.44,.90,.765,.69),(.45,.11,.90,.945,.40,.87,.70,.70),(-.1,.11,.92,.945,.40,.87,.735,.74),(-.7,.11,.94,.985,.48,.92,.80,.79),(-1.30,.12,.93,1.015,.54,.955,.865,.82),(-1.80,.16,.90,.995,.58,.93,.85,.835),(-2.10,.24,.86,.955,.60,.88,.825,.82),(-2.22,.29,.80,.90,.60,.83,.80,.80),(-2.28,.33,.76,.85,.60,.78,.775,.775)],
 canopy=[(1.18,.70,.66,.62,.655),(.95,.74,.68,.60,.775),(.60,.77,.69,.575,.945),(.25,.785,.71,.565,1.075),(-.10,.79,.73,.56,1.135),(-.45,.785,.76,.545,1.13),(-.85,.76,.79,.50,1.07),(-1.30,.70,.82,.43,.965),(-1.75,.60,.83,.35,.865),(-2.0,.55,.82,.32,.80)],
 door=[(.78,.20),(.86,.40),(.72,.70),(.2,.76),(-.42,.78),(-.55,.55),(-.42,.20)],
 sidewin=[(.70,.76),(.32,1.0),(.02,1.06),(-.30,1.055),(-.55,.98),(-.66,.83)], pillar=None, ws=(1.10,.10), rearwin=(-.62,-1.55,.33),
 head=[(.50,.44),(.86,.50),(.93,.60),(.84,.60),(.55,.50)], head_y=1.62, drl=[(.50,.425),(.90,.485),(.90,.50),(.50,.442)],
 grille=[(-.40,.19),(.40,.19),(.36,.31),(-.36,.31)], intake=[(.50,.18),(.83,.20),(.86,.36),(.56,.33)],
 tail=[(.0,.70),(.82,.70),(.90,.735),(.82,.752),(.0,.735)], tailbar=True, rgrille=[(-.80,.50),(.80,.50),(.84,.67),(-.84,.67)], plate_z=.42,
 vent=[(-.62,.30),(-.80,.34),(-.98,.62),(-.80,.72),(-.62,.60)], hood=[(.42,2.02),(.62,1.55),(.60,1.22),(-.60,1.22),(-.62,1.55),(-.42,2.02)],
 trunk=None, exhaust=[(.11,.585,.055),(-.11,.585,.055)], wing='active', splitter=.05, diffuser=True, mirror=(.80,.80,.80), black_low=.17, louvers=True, handle=(-.30,.68))
# ------------------------------------------------------------------ Bisonte: muscle coupe
CARS['bisonte']=dict(rlines=[[(-1.2,.645),(1.2,.645),(1.2,-1),(-1.2,-1)]],
 paint=(.02,.07,.32), sharp=.85, wheels=dict(yf=1.42,yr=-1.36,R=.355,Rr=.365,W=.25,Wr=.30,rim=.26,rimr=.265,style='five',track=.83,trackr=.825),arch=.395,archr=.405,carve=[(.95,-.90,.74,.78,.20,.030)],
 body=[(2.40,.24,.70,.78,.44,.74,.66,.67),(2.36,.20,.82,.88,.45,.83,.74,.755),(2.20,.17,.88,.93,.46,.885,.80,.82),(1.80,.16,.90,.955,.48,.905,.84,.875),(1.42,.16,.90,.965,.50,.915,.86,.91),(.9,.16,.90,.945,.50,.905,.86,.935),(.3,.16,.90,.94,.50,.90,.875,.94),(-.5,.16,.905,.945,.50,.905,.90,.94),(-1.0,.16,.91,.97,.52,.925,.94,.95),(-1.36,.17,.91,.98,.54,.93,.955,.955),(-1.8,.20,.89,.965,.56,.915,.95,.96),(-2.2,.27,.86,.93,.58,.88,.935,.96),(-2.36,.31,.82,.89,.60,.85,.92,.94),(-2.40,.34,.78,.85,.60,.81,.89,.90)],
 canopy=[(.98,.76,.86,.68,.90),(.80,.785,.865,.655,1.01),(.50,.80,.87,.63,1.18),(.15,.81,.875,.61,1.335),(-.20,.81,.88,.60,1.39),(-.60,.805,.90,.595,1.38),(-1.0,.79,.92,.58,1.30),(-1.45,.76,.94,.56,1.13),(-1.85,.72,.94,.55,.965),(-1.95,.70,.93,.55,.93)],
 door=[(.88,.24),(.90,.60),(.84,.885),(-.42,.905),(-.50,.60),(-.42,.24)],
 sidewin=[(.66,.945),(.22,1.245),(-.10,1.305),(-.52,1.295),(-.62,1.18),(-.70,.965)], pillar=None, quarter=[(-.80,.98),(-.74,1.17),(-.70,1.25),(-.92,1.20),(-1.22,1.02)], ws=(.90,.06), rearwin=(-.98,-1.80,.50),
 head=[(.50,.60),(.80,.60),(.82,.72),(.50,.72)], head_y=2.15, drl=None, roundhead=[(.70,.655,.062),(.54,.655,.05)],
 grille=[(-.82,.55),(.82,.55),(.84,.735),(-.84,.735)], intake=[(-.55,.26),(.55,.26),(.62,.42),(-.62,.42)], intake_c=True,
 tail=[(.34,.70),(.84,.70),(.85,.84),(.34,.84)], tailseg=True, rgrille=[(-.86,.68),(.86,.68),(.87,.86),(-.87,.86)], plate_z=.55,
 vent=None, hood=[(.66,2.28),(.72,1.6),(.74,1.02),(-.74,1.02),(-.72,1.6),(-.66,2.28)], trunk=[(.66,-2.30),(.68,-1.98),(-.68,-1.98),(-.66,-2.30)],
 exhaust=[(.60,.33,.05),(.47,.33,.05),(-.60,.33,.05),(-.47,.33,.05)], wing='duck', splitter=.06, diffuser=True, mirror=(.86,.62,.99), black_low=.22, stripes=(.09,.27), scoop=True, handle=(-.30,.80))
# ------------------------------------------------------------------ Tuono: rally hot hatch
CARS['tuono']=dict(rlines=[[(-.60,.50),(.60,.50),(.62,.745),(.50,1.2),(-.50,1.2),(-.62,.745)],[(-1.2,.44),(1.2,.44),(1.2,-1),(-1.2,-1)]],
 paint=(.05,.28,.85), sharp=.6, wheels=dict(yf=1.27,yr=-1.27,R=.335,Rr=.335,W=.235,Wr=.235,rim=.245,rimr=.245,style='mesh',track=.80,trackr=.80),arch=.370,archr=.370,carve=[(.85,-.85,.80,.86,.20,.028),(.80,-.80,.42,.40,.14,.020)],
 body=[(2.02,.22,.66,.74,.44,.70,.66,.67),(1.98,.18,.80,.85,.45,.78,.735,.75),(1.82,.155,.86,.905,.46,.845,.80,.83),(1.50,.15,.875,.935,.50,.875,.87,.90),(1.27,.15,.88,.945,.52,.885,.895,.935),(.85,.15,.875,.92,.52,.875,.92,.985),(.3,.15,.875,.905,.52,.865,.935,.99),(-.4,.15,.88,.91,.52,.87,.955,.99),(-.9,.15,.885,.94,.55,.885,.975,.99),(-1.27,.16,.885,.95,.56,.89,.985,.99),(-1.65,.20,.87,.93,.58,.875,.985,.99),(-1.88,.25,.84,.89,.60,.845,.975,.985),(-1.95,.29,.80,.855,.60,.81,.96,.965)],
 canopy=[(1.05,.74,.90,.70,.94),(.85,.78,.91,.67,1.06),(.55,.80,.925,.645,1.24),(.22,.81,.94,.63,1.385),(-.15,.81,.95,.62,1.45),(-.70,.805,.96,.615,1.455),(-1.25,.79,.97,.60,1.42),(-1.62,.775,.98,.585,1.34),(-1.82,.76,.985,.57,1.12),(-1.92,.75,.985,.56,.975)],
 door=[(.78,.22),(.84,.60),(.74,.945),(-.20,.965),(-.24,.6),(-.20,.22)], door2=[(-.23,.22),(-.27,.6),(-.23,.965),(-.88,.98),(-.96,.80),(-.86,.55),(-.80,.22)],
 sidewin=[(.68,1.01),(.24,1.30),(-.02,1.365),(-.50,1.375),(-1.02,1.35),(-1.16,1.16),(-1.10,1.04)], pillar=-.22, ws=(.96,.05), rearwin=(-1.60,-1.88,.50),
 head=[(.46,.60),(.80,.64),(.90,.76),(.82,.79),(.50,.70)], head_y=1.60, drl=[(.48,.59),(.86,.655),(.87,.675),(.48,.612)],
 grille=[(-.44,.58),(.44,.58),(.47,.70),(-.47,.70)], intake=[(-.62,.22),(.62,.22),(.74,.46),(-.74,.46)], intake_c=True,
 tail=[(.55,.78),(.86,.78),(.92,.86),(.88,.95),(.62,.93)], tailbar=False, rgrille=[(-.60,.27),(.60,.27),(.66,.42),(-.66,.42)], plate_z=.70,
 vent=None, hood=[(.62,1.86),(.70,1.4),(.72,1.12),(-.72,1.12),(-.70,1.4),(-.62,1.86)], trunk=None,
 exhaust=[(.50,.30,.052),(-.50,.30,.052)], wing='roof', splitter=.05, diffuser=True, mirror=(.86,.60,1.06), black_low=.20, scoop=True, flaps=True, handle=(-.08,.86), stripes=None)
# ------------------------------------------------------------------ Duna: trophy off-roader
CARS['duna']=dict(rlines=[[(-.62,.74),(.62,.74),(.64,1.6),(-.64,1.6)]],
 paint=(.85,.33,.03), sharp=.95, wheels=dict(yf=1.50,yr=-1.45,R=.45,Rr=.45,W=.32,Wr=.32,rim=.235,rimr=.235,style='steel',track=.88,trackr=.88),arch=.53,archr=.53,carve=[(.9,-.9,1.12,1.12,.22,.022)],offroad=True,
 body=[(2.30,.62,.66,.74,.82,.72,1.05,1.06),(2.26,.56,.80,.86,.83,.82,1.12,1.13),(2.10,.52,.88,.92,.84,.885,1.17,1.18),(1.50,.50,.90,.95,.86,.91,1.21,1.24),(.9,.48,.90,.94,.86,.905,1.23,1.27),(.2,.46,.90,.93,.86,.90,1.24,1.28),(-.6,.46,.90,.93,.86,.90,1.25,1.28),(-1.45,.50,.90,.95,.88,.91,1.26,1.28),(-2.0,.56,.88,.93,.88,.89,1.26,1.27),(-2.26,.62,.84,.88,.88,.85,1.24,1.25),(-2.30,.65,.78,.83,.88,.80,1.20,1.21)],
 canopy=[(1.02,.78,1.22,.72,1.24),(.88,.80,1.23,.70,1.38),(.62,.815,1.235,.68,1.62),(.42,.82,1.24,.675,1.76),(.15,.82,1.245,.67,1.82),(-.6,.82,1.25,.67,1.83),(-1.3,.815,1.255,.665,1.82),(-1.85,.81,1.26,.655,1.78),(-2.05,.80,1.26,.645,1.60),(-2.18,.79,1.255,.64,1.24)],
 door=[(.84,.52),(.88,.86),(.80,1.245),(.0,1.255),(-.02,.86),(.0,.52)], door2=[(-.03,.52),(-.05,.86),(-.03,1.255),(-.80,1.26),(-.88,1.05),(-.82,.80),(-.76,.52)],
 sidewin=[(.66,1.31),(.38,1.65),(.22,1.725),(-.6,1.735),(-1.70,1.71),(-1.82,1.60),(-1.86,1.33)], pillar=-.0, pillar2=-.92, ws=(.95,.04), rearwin=(-1.92,-2.15,.56),
 head=[(.50,.86),(.80,.86),(.82,1.06),(.50,1.06)], head_y=2.05, drl=None, roundhead=[(.655,.955,.092)],
 grille=[(-.80,.83),(.80,.83),(.82,1.08),(-.82,1.08)], intake=None,
 tail=[(.70,.92),(.86,.92),(.87,1.16),(.72,1.16)], tailbar=False, rgrille=None, plate_z=.80,
 vent=None, hood=[(.64,2.18),(.70,1.5),(.72,1.05),(-.72,1.05),(-.70,1.5),(-.64,2.18)], trunk=None,
 exhaust=[(.55,.56,.045)], wing=None, splitter=0, diffuser=False, mirror=(.88,.72,1.38), black_low=.10, cladding=True, rack=True, bullbar=True, handle=(.12,1.12), handle2=(-.70,1.13))
# ------------------------------------------------------------------ Classica: 60s grand tourer
CARS['classica']=dict(
 paint=(.55,.56,.50), sharp=.35, wheels=dict(yf=1.25,yr=-1.22,R=.325,Rr=.325,W=.19,Wr=.20,rim=.225,rimr=.225,style='mesh',track=.74,trackr=.74,rim_mat='chrome'),arch=.352,archr=.352,carve=[(.80,-.80,.66,.66,.2,.012)],
 body=[(2.22,.30,.42,.50,.44,.44,.56,.57),(2.14,.25,.60,.66,.45,.58,.63,.66),(1.95,.21,.74,.785,.46,.69,.70,.74),(1.60,.185,.79,.845,.48,.75,.785,.82),(1.25,.18,.80,.865,.50,.77,.83,.87),(.8,.18,.80,.85,.50,.77,.82,.90),(.2,.18,.80,.835,.50,.77,.815,.89),(-.5,.18,.80,.84,.50,.78,.83,.88),(-1.0,.18,.80,.865,.51,.79,.86,.88),(-1.22,.18,.80,.87,.52,.79,.865,.875),(-1.6,.20,.77,.84,.53,.76,.835,.845),(-1.95,.25,.70,.77,.54,.69,.765,.785),(-2.15,.30,.58,.66,.54,.58,.70,.72),(-2.22,.34,.48,.54,.54,.48,.65,.66)],
 canopy=[(.72,.66,.84,.59,.87),(.58,.68,.84,.575,.96),(.36,.695,.84,.555,1.10),(.10,.70,.84,.54,1.20),(-.20,.70,.845,.53,1.235),(-.55,.695,.85,.515,1.22),(-.95,.67,.86,.48,1.13),(-1.35,.62,.85,.43,1.0),(-1.75,.54,.82,.37,.86),(-1.92,.50,.78,.34,.78)],
 door=[(.62,.25),(.68,.55),(.60,.83),(-.44,.845),(-.50,.55),(-.40,.25)],
 sidewin=[(.44,.905),(.12,1.12),(-.10,1.165),(-.45,1.155),(-.52,1.05),(-.54,.915)], pillar=None, quarter=[(-.61,.93),(-.60,1.05),(-.55,1.13),(-.80,1.08),(-1.06,.955)], ws=(.64,.05), rearwin=(-.85,-1.55,.36),
 head=[(.50,.50),(.70,.50),(.70,.70),(.50,.70)], head_y=1.7, drl=None, roundhead=[(.575,.600,.085)], headround=True,
 grille=[(-.32,.42),(.32,.42),(.34,.48),(.30,.555),(-.30,.555),(-.34,.48)], intake=None,
 tail=[(.40,.55),(.58,.55),(.60,.62),(.40,.62)], roundtail=[(.50,.60,.042),(.39,.60,.036)], tailbar=False, rgrille=None, plate_z=.44,
 vent=[(.98,.42),(.80,.44),(.80,.62),(.98,.60)], hood=[(.30,2.0),(.56,1.4),(.60,.80),(-.60,.80),(-.56,1.4),(-.30,2.0)], trunk=[(.40,-2.05),(.44,-1.80),(-.44,-1.80),(-.40,-2.05)],
 exhaust=[(.34,.25,.032),(.25,.25,.032),(-.34,.25,.032),(-.25,.25,.032)], wing=None, splitter=0, diffuser=False, mirror=(.76,.50,.93), black_low=.0, bumper=True, wire=True, handle=(-.30,.74))
# ------------------------------------------------------------------ Kaze: JDM coupe with a tall wing
CARS['kaze']=dict(rlines=[[(-1.2,.655),(-.32,.655),(-.32,.50),(.32,.50),(.32,.655),(1.2,.655),(1.2,-1),(-1.2,-1)]],
 paint=(.72,.74,.78), sharp=.65, wheels=dict(yf=1.32,yr=-1.30,R=.335,Rr=.34,W=.255,Wr=.285,rim=.25,rimr=.255,style='turbine',track=.825,trackr=.82),arch=.367,archr=.372,carve=[(.90,-.90,.66,.74,.18,.030),(.85,-.85,.34,.30,.12,.018)],
 body=[(2.26,.18,.70,.76,.36,.68,.52,.53),(2.21,.14,.84,.88,.37,.80,.585,.61),(2.02,.125,.90,.945,.40,.865,.665,.70),(1.65,.12,.905,.965,.44,.90,.755,.80),(1.32,.12,.905,.98,.48,.91,.80,.845),(.85,.12,.89,.945,.48,.89,.815,.875),(.3,.12,.885,.925,.48,.88,.83,.885),(-.5,.12,.89,.935,.50,.885,.86,.89),(-.95,.125,.90,.975,.52,.905,.895,.90),(-1.30,.13,.905,.99,.54,.915,.91,.91),(-1.75,.17,.885,.965,.56,.895,.905,.92),(-2.1,.24,.85,.92,.58,.86,.885,.915),(-2.22,.28,.81,.88,.58,.82,.865,.88),(-2.27,.31,.77,.84,.58,.78,.84,.85)],
 canopy=[(.98,.74,.82,.66,.85),(.80,.765,.825,.64,.965),(.50,.785,.83,.615,1.12),(.18,.79,.84,.60,1.245),(-.15,.79,.85,.59,1.30),(-.55,.785,.865,.58,1.295),(-.95,.765,.88,.56,1.22),(-1.35,.73,.90,.53,1.08),(-1.72,.68,.91,.50,.945),(-1.85,.66,.90,.49,.90)],
 door=[(.80,.18),(.86,.50),(.76,.835),(-.42,.87),(-.50,.60),(-.40,.18)],
 sidewin=[(.64,.90),(.22,1.165),(-.05,1.225),(-.48,1.22),(-.60,1.10),(-.66,.935)], pillar=None, quarter=[(-.74,.95),(-.70,1.10),(-.62,1.19),(-.88,1.14),(-1.18,.985)], ws=(.90,.06), rearwin=(-.92,-1.70,.45),
 head=[(.50,.50),(.86,.54),(.93,.65),(.84,.68),(.56,.60)], head_y=1.78, drl=[(.52,.488),(.88,.53),(.89,.55),(.52,.508)],
 grille=[(-.42,.42),(.42,.42),(.44,.50),(-.44,.50)], intake=[(-.66,.17),(.66,.17),(.74,.37),(-.74,.37)], intake_c=True,
 tail=[(.40,.70),(.84,.70),(.86,.82),(.40,.82)], tailbar=False, roundtail=[(.70,.76,.060),(.50,.76,.060)], rgrille=None, plate_z=.54,
 vent=[(.86,.30),(.74,.32),(.66,.60),(.80,.62)], hood=[(.58,2.08),(.70,1.5),(.72,1.05),(-.72,1.05),(-.70,1.5),(-.58,2.08)], trunk=[(.66,-2.16),(.68,-1.88),(-.68,-1.88),(-.66,-2.16)],
 exhaust=[(.58,.30,.055),(.44,.30,.055),(-.58,.30,.055),(-.44,.30,.055)], wing='gt', splitter=.06, diffuser=True, mirror=(.84,.62,.94), black_low=.18, handle=(-.30,.745), hoodvent=True)

def build(name,c,wheels=True):
    bpy.ops.wm.read_factory_settings(use_empty=True)
    MATS['paint']=(c['paint'],)+MATS['paint'][1:]
    w=c['wheels']; body=Body(c['body'],c['sharp'],c.get('carve')); can=Canopy(c['canopy'],edge=c.get('edge',.07)); cz=lambda y:can.g(1,y)
    root=bpy.data.objects.new('car',None); bpy.context.collection.objects.link(root)
    B=Builder('body'); G=Builder('glass')
    s=body.soup()
    yF,yB=body.y1+.036,body.y0-.036
    def both_add(soup,m,off=0.,b=B): b.add(soup,m,off); b.add(soup.mirror(),m,off)
    def recess(soup,depth,m,wall='gap',vec=None):
        """push region in by depth with side walls"""
        q=soup.copy(); 
        if vec is None: q.P=q.P-q.N*depth
        else: q.P=q.P+np.array(vec)*depth
        both_add(q,m)
        for ss in (soup,soup.mirror()):
            if vec is None: B.walls(ss,0,-depth,wall,flip=True)
            else: B.walls(ss,0,depth,wall,vec=lambda p:np.array(vec),flip=False if False else False)
        return q
    MID=lambda p:abs(p[0])>1e-4        # skip the symmetry seam
    def rec(soup,depth,m,wall='gap'):
        q=soup.copy(); q.P=q.P-q.N*depth; both_add(q,m)
        for ss in (soup,soup.mirror()): B.walls(ss,0,-depth,wall,keep=MID,flip=True)
        return q
    # wheel arches ---------------------------------------------------------
    archcut=[]
    for (y,r,R) in ((w['yf'],c['arch'],w['R']),(w['yr'],c['archr'],w['Rr'])):
        a,s=s.cut(circle(y,R+.01,r,.62))
        lipw=.07 if c.get('cladding') else .018
        lip,s=s.cut(circle(y,R+.01,r+lipw,.62))
        off=.022 if c.get('cladding') else .009
        both_add(lip,'plastic' if c.get('cladding') else 'paint',off)
        near=lambda p,y=y,R=R,r=r,l=lipw: math.hypot(p[1]-y,p[2]-R-.01)<r+l*.5
        for ss in (lip,lip.mirror()):
            B.walls(ss,off,0,'plastic' if c.get('cladding') else 'paint',keep=lambda p:not near(p),flip=False)
            sg=1 if ss.P[...,0].mean()>0 else -1
            B.walls(ss,off,.0,'gap',keep=near,flip=False)
            # deep inner tub
            e=[(A,Bb) for A,Bb,_,_ in ss.boundary() if near((A+Bb)/2)]
            P=[];N=[]
            for A,Bb in e:
                A=A+np.array([off*sg,0,0]);Bb=Bb+np.array([off*sg,0,0]);A2=A.copy();B2=Bb.copy();A2[0]=B2[0]=sg*.55;A2[2]=min(A2[2],body.deck(A2[1])-.03);B2[2]=min(B2[2],body.deck(B2[1])-.03)
                n=np.array([0,y-(A[1]+Bb[1])/2,R-(A[2]+Bb[2])/2]); n/=np.linalg.norm(n)+1e-9
                for t in ([A,Bb,B2],[A,B2,A2]):
                    t=np.array(t); g=np.cross(t[1]-t[0],t[2]-t[0]); 
                    if g@n<0: t=t[::-1]
                    P.append(t);N.append([n]*3)
            B.tris(P,N,'gap')
        ang=np.linspace(0,2*np.pi,28,endpoint=False); disc=[(y+(r+.01)*math.cos(q),max(R*.95,min(R+.01+(r+.01)*math.sin(q),body.deck(y+(r+.01)*math.cos(q))-.03))) for q in ang]
        for sg in (-1,1): B.obj(prism(disc,sg*.55-.01,sg*.55+.01,'gap'))
    # lower black sill -----------------------------------------------------
    if c['black_low']:
        lo,s=s.cut(lambda P,N,Q:P[:,2]-(c['black_low']+np.maximum(0,(-P[:,1]-1.7))*.35)); both_add(lo,'plastic')
    # front lamps ----------------------------------------------------------
    hy=c['head_y']
    lampcol='gloss'
    if c.get('headround'):
        for (x,z,r) in c['roundhead']:
            f=lambda P,N,Q:np.maximum(np.hypot(P[:,0]-x,P[:,2]-z)-r,hy-P[:,1]); h,s=s.cut(f); ring,s=s.cut(lambda P,N,Q:np.maximum(np.hypot(P[:,0]-x,P[:,2]-z)-r-.012,hy-P[:,1]))
            both_add(ring,'chrome',.006); yy=float(h.P[...,1].mean())
            for sg in (-1,1):
                B.obj(lathe([(.001,yy-.075),(r*.45,yy-.06),(r*.8,yy-.02),(r,yy+.012)],'chrome',24,'y')) if False else None
                o=lathe([(.001,-.07),(r*.5,-.055),(r*.85,-.02),(r*1.02,.01)],'chrome',28,'y'); o.location=(sg*x,yy,z); bpy.context.view_layer.update(); B.obj(o)
                B.obj(ellipsoid((sg*x,yy-.045,z),(.022,.022,.022),'head',2))
                o=ellipsoid((sg*x,yy-.0,z),(r,.030,r),'lens',3); bpy.context.view_layer.update(); G.obj(o)
    else:
        fr=lambda poly,r=.008:front(poly,hy,r)
        if c['grille'] and c.get('roundhead'):     # full-width grille with round lamps
            g,s=s.cut(fr(c['grille'])); q=rec(g,.055,'grille','gloss'); 
            for (x,z,r) in c['roundhead']:
                yy=float(np.max(g.P[...,1][np.hypot(g.P[...,0]-x,g.P[...,2]-z)<.12])) if (np.hypot(g.P[...,0]-x,g.P[...,2]-z)<.12).any() else yF
                for sg in (-1,1):
                    o=lathe([(.001,-.055),(r*.5,-.045),(r*.86,-.015),(r*.9,.0),(r,.004),(r*1.06,-.012),(r*1.06,-.07)],'chrome',28,'y',['chrome','chrome','chrome','gloss','gloss','gloss']); o.location=(sg*x,yy-.012,z); bpy.context.view_layer.update(); B.obj(o)
                    o=lathe([(r*.62,-.028),(r*.80,-.012)],'drl',28,'y'); o.location=(sg*x,yy-.008,z); bpy.context.view_layer.update(); B.obj(o)
                    B.obj(ellipsoid((sg*x,yy-.045,z),(r*.33,.02,r*.33),'head',2))
                    o=ellipsoid((sg*x,yy-.018,z),(r*.9,.018,r*.9),'lens',2); bpy.context.view_layer.update(); G.obj(o)
            zz=[p[1] for p in c['grille']]; n=4 if not c.get('cladding') else 7
            if c.get('cladding'):
                for i in range(n):
                    x=-.45+.9*i/(n-1); B.obj(box((x,yF-.035,(min(zz)+max(zz))/2),(.045,.05,max(zz)-min(zz)-.02),'paint',.008))
            else:
                for i in range(n): 
                    z=min(zz)+.02+(max(zz)-min(zz)-.04)*i/(n-1); B.obj(box((0,yF-.045,z),(.84,.02,.010),'gloss',.003))
        else:
            if c.get('drl'):
                d,s=s.cut(fr(c['drl'],.002)); both_add(d,'drl',.002)
            h,s=s.cut(fr(c['head'])); G.add(h,'lens',.001); G.add(h.mirror(),'lens',.001)
            q=rec(h,.05,lampcol,'gloss')
            H=np.array(c['head']); cx,czz=H.mean(0)
            yy=[]
            for i,t in enumerate((.32,.55,.78)):
                x=H[:,0].min()+(H[:,0].max()-H[:,0].min())*t; m=np.abs(h.P[...,0]-x)<.05
                if not m.any(): continue
                z=float(h.P[...,2][m].mean()); y=float(h.P[...,1][m].mean())
                for sg in (-1,1):
                    B.obj(cyl((sg*x,y-.035,z),.030,.05,'chrome','y',20,bev=.004)); B.obj(ellipsoid((sg*x,y-.012,z),(.022,.012,.022),'head',2))
            if c['grille']:
                g,s=s.cut(fr(c['grille'])); rec(g,.05,'grille','gloss')
                zz=[p[1] for p in c['grille']]; xx=max(p[0] for p in c['grille'])
                for i in range(1,4):
                    z=min(zz)+(max(zz)-min(zz))*i/4; B.obj(box((0,yF-.045,z),(xx*1.86,.02,.008),'gloss',.002))
    if c.get('headround') and c['grille']:
        g,s=s.cut(front(c['grille'],hy,.02)); ring,s=s.cut(front(c['grille'],hy,.034)); both_add(ring,'chrome',.008); rec(g,.05,'grille','gap')
        for i in range(7): B.obj(cyl(((i-3)*.085,yF-.02,.488),.005,.13,'chrome','z',8))
        for z in (.455,.488,.52): B.obj(cyl((0,yF-.02,z),.005,.62,'chrome','x',8))
    if c.get('intake'):
        g,s=s.cut(front(c['intake'],1.7,.012)); rec(g,.07,'grille','gap')
        zz=[p[1] for p in c['intake']]
        if c.get('intake_c'):
            for i in range(1,4): B.obj(box((0,yF-.05,min(zz)+(max(zz)-min(zz))*i/4),(1.1,.03,.007),'gloss',.002))
    # tail ------------------------------------------------------------------
    ty=yB+.42
    if c.get('rgrille'):
        t,rest=s.cut(rear(c['tail'],ty,.004)); 
        g,rest=rest.cut(rear(c['rgrille'],ty,.01)); s=rest; rec(g,.035,'gloss' if c.get('tailseg') else 'grille','gap')
    else: t,s=s.cut(rear(c['tail'],ty,.004))
    if c.get('roundtail'):
        rec(t,.02,'gloss','gloss')
        for (x,z,r) in c['roundtail']:
            yy=yB+.012
            m=np.hypot(t.P[...,0]-x,t.P[...,2]-z)<.09
            if m.any(): yy=float(t.P[...,1][m].min())
            for sg in (-1,1):
                o=lathe([(.001,-.004),(r*.45,.0),(r*.5,.004),(r*.55,-.012),(r*.86,-.010),(r*.92,.0),(r,.006),(r*1.1,.02),(r*1.1,.05)],'tail',28,'y',['gloss','gloss','gloss','tail','tail','chrome','chrome','chrome']); o.location=(sg*x,yy,z); bpy.context.view_layer.update(); B.obj(o)
    else:
        rec(t,.012,'tail','gloss')
        T_=np.array(c['tail']); 
        if c.get('tailseg'):
            for i in range(1,3):
                x=T_[:,0].min()+(T_[:,0].max()-T_[:,0].min())*i/3; m=np.abs(t.P[...,0]-x)<.05
                for sg in (-1,1): B.obj(box((sg*x,float(t.P[...,1][m].mean()),T_[:,1].mean()),(.022,.05,T_[:,1].max()-T_[:,1].min()+.01),'gloss',.003))
    # vents / side intakes ---------------------------------------------------
    if c.get('vent'):
        v,s=s.cut(side(c['vent'],.01)); rec(v,.06,'grille','gap')
        V=np.array(c['vent']); 
        for i in range(1,4):
            z=V[:,1].min()+(V[:,1].max()-V[:,1].min())*i/4; ym=V[:,0].mean()
            for sg in (-1,1): B.obj(box((sg*(body.side_x(ym,z)-.022),ym,z),(.02,(V[:,0].max()-V[:,0].min())*.72,.008),'gloss',.002))
    # shut lines ------------------------------------------------------------
    L=[side(c['door'],.02)]
    if c.get('door2'): L.append(side(c['door2'],.02))
    for d in L:
        g,s=s.strip(d); both_add(g,'gap',-.004)
    if c.get('hood'):
        zmin=min(body.top(1.3),body.top(2.0))-.12
        g,s=s.strip(topv(c['hood'],zmin,.03)); both_add(g,'gap',-.004)
    if c.get('trunk'):
        g,s=s.strip(topv(c['trunk'],body.top(-2.0)-.10,.03)); both_add(g,'gap',-.004)
    for poly in c.get('rlines',[]):
        g,s=s.strip(rear(poly,yB+.5,.02)); both_add(g,'gap',-.004)
    # bumper splits
    for y0,z0,z1 in ((w['yf']+c['arch']+.02,.0,9),(w['yr']-c['archr']-.02,.0,9)):
        z1=float(body.f[5](y0))-.07; z0=c['black_low']+.02
        reg,s=s.cut(lambda P,N,Q:np.maximum.reduce([np.abs(P[:,1]-y0)-.12,.45-P[:,0],P[:,2]-z1,z0-P[:,2]])); g,reg=reg.strip(lambda P,N,Q:P[:,1]-y0-(P[:,2]-.5)*.25*np.sign(y0),.003); s=Soup.cat([s,reg]); both_add(g,'gap',-.004)
    fc=c.get('fuel',(w['yr']+.02,.0)); fz=body.f[5](fc[0])-.055
    # stripes ---------------------------------------------------------------
    if c.get('stripes'):
        a,b=c['stripes']; st=lambda P,N,Q:np.maximum(np.maximum(a-P[:,0],P[:,0]-b),.5-P[:,2]); g,s=s.cut(st); both_add(g,'paint2')
    both_add(s,'paint')
    # ------------------------------------------------------------- canopy
    k=can.soup(); 
    wy,wt=c['ws']
    roofy=[y for y in np.linspace(can.y0,can.y1,200) if can.g(3,y)>max(r[4] for r in c['canopy'])-.055]; y_ws=max(roofy)+wt*.0
    sw=side(c['sidewin'],.012,.2)
    top_x=lambda y:can.g(2,y)
    # windshield: top-facing area ahead of the roof
    wsf=lambda P,N,Q:np.maximum.reduce([y_ws-P[:,1]+.0*P[:,0]-(P[:,0]**2)*.10, P[:,0]-top_x(P[:,1])-.012, (can.g(1,P[:,1])+.022)-P[:,2]+(P[:,0]**2)*.0, P[:,1]-wy+(P[:,0]**2)*.25])
    r0,r1,rx=c['rearwin']; rw=lambda P,N,Q:np.maximum.reduce([P[:,1]-r0-(P[:,0]**2)*-.12, r1-P[:,1], P[:,0]-(top_x(P[:,1])-.045),(can.g(1,P[:,1])+.02)-P[:,2]])
    GL=[]
    def glass(f,seal=.016):
        nonlocal k
        g,k=k.cut(f); ring,k=k.cut(lambda P,N,Q:f(P,N,Q)-seal); GL.append(g)
        both_add(ring,'gloss',.0015); both_add(g,'glass',-.004,G)
        for ss in (g,g.mirror()): B.walls(ss,.0015,-.012,'gap',keep=MID,flip=True)
    glass(wsf); 
    if c.get('pillar') is not None:
        for px in (c['pillar'],c.get('pillar2')):
            if px is None: continue
            pl,k=k.cut(lambda P,N,Q:np.maximum(np.abs(P[:,1]-px)-.045,sw(P,N,Q)-.004)); both_add(pl,'gloss',.002)
    glass(sw)
    if c.get('quarter'): glass(side(c['quarter'],.01,.2))
    glass(rw)
    if c.get('louvers'):
        for i in range(5):
            y=-.95-.17*i; B.obj(box((0,y,float(can.g(3,y))+.012),(float(can.g(2,y))*1.35,.10,.010),'gloss',.003,rot=(.16,0,0)))
    if c.get('door2') or True:
        for d in ([c['door']]+([c['door2']] if c.get('door2') else [])):
            pass
    if c.get('stripes'):
        a,b=c['stripes']; g,k=k.cut(lambda P,N,Q:np.maximum(a-P[:,0],P[:,0]-b)); both_add(g,'paint2')
    both_add(k,'paint')
    # ------------------------------------------------------------- details
    # interior tub
    fl=c['body'][len(c['body'])//2][1]; zt=max(r[4] for r in c['canopy']); cw=c['canopy'][len(c['canopy'])//2][1]
    seatz=fl+.18; yS=(y_ws+min(p[0] for p in c['sidewin']))/2-.12 if not c.get('door2') else -.12
    yS=min(yS,-.02)
    ya,yb=c['canopy'][0][0]-.15,c['canopy'][-1][0]+.35
    if name=='falco': yb=-.75
    B.obj(box((0,(ya+yb)/2,fl+.05),(cw*1.9,ya-yb,.03),'interior'))
    for sg in (-1,1): B.obj(box((sg*(cw-.05),(ya+yb)/2,(fl+cz(0))/2),(.03,ya-yb,cz(0)-fl-.02),'interior'))
    dz=cz(.6)-.02; dy=max(yS+.72,c['canopy'][0][0]-.52)
    B.obj(box((0,dy+.10,dz-.09),(cw*1.86,.42,.20),'interior',.05,seg=3)); B.obj(box((0,dy-.12,dz-.02),(.30,.03,.13),'gloss',.01)); B.obj(box((0,yS+.25,fl+.22),(.20,.9,.22),'interior',.03))
    B.obj(box((-.36,dy-.10,dz+.0),(.26,.05,.09),'gloss',.015))
    for sx in (-.36,.36):
        B.obj(box((sx,yS,seatz),(.46,.50,.14),'seat',.05,seg=3)); B.obj(box((sx,yS-.27,seatz+.30),(.45,.13,.58),'seat',.05,rot=(-.18*-1,0,0),seg=3)); B.obj(box((sx,yS-.335,seatz+.66),(.24,.09,.17),'seat',.035,rot=(.18,0,0),seg=3))
        for s2 in (-1,1): B.obj(box((sx+s2*.21,yS-.20,seatz+.28),(.07,.16,.42),'interior',.03,rot=(.18,0,0)))
    if c.get('door2'): B.obj(box((0,yS-1.0,seatz+.02),(1.2,.5,.16),'seat',.05)); B.obj(box((0,yS-1.28,seatz+.32),(1.2,.13,.56),'seat',.05,rot=(.2,0,0)))
    # underbody, door handles, fuel cap, plates
    uy=np.linspace(yB+.22,yF-.22,12); uw=[min(.75,body.width(y)-.13) for y in uy]; B.obj(prism([(x,y) for x,y in zip(uw,uy)]+[(-x,y) for x,y in zip(uw[::-1],uy[::-1])],fl+.02,fl+.05,'gap','xy'))
    for hk in ('handle','handle2'):
        if c.get(hk):
            y,z=c[hk]
            for sg in (-1,1):
                x=body.side_x(y,z); B.obj(box((sg*(x+.006),y,z),(.022,.17,.024),'chrome' if c.get('bumper') else 'paint',.008,rot=(0,0,0),seg=3))
    for sg in (1,): 
        x=body.side_x(fc[0],fz); 
    B.obj(box((0,yB-.012 if not c.get('wire') else yB-.05,c['plate_z']),(.46,.012,.115),'plate',.004)); B.obj(box((0,yB-.006 if not c.get('wire') else yB-.044,c['plate_z']),(.49,.012,.14),'gloss',.004))
    B.obj(cyl((0,yF+.004,c.get('badge',c['body'][0][6]-.045)),.032,.008,'chrome','y',24,bev=.002))
    # mirrors
    mx,my,mz=c['mirror']
    for sg in (-1,1):
        m='chrome' if c.get('bumper') else 'paint'
        o=box((sg*(mx+.13),my,mz+.03),(.21,.12,.115),m,.045,rot=(0,0,-sg*.12),seg=5); B.obj(o)
        B.obj(box((sg*(mx+.13),my-.058,mz+.03),(.175,.012,.085),'chrome',.004,rot=(0,0,-sg*.12)))
        B.obj(tube([(sg*(mx-.08),my+.03,mz-.05),(sg*(mx+.03),my+.01,mz-.01),(sg*(mx+.10),my,mz+.01)],[.016,.014,.012],'gloss',8))
    # splitter, skirts, diffuser
    if c['splitter']:
        zf=c['body'][0][1]-.055; e=c['splitter']
        ys=np.linspace(w['yf']+c['arch']+.05,yF,14); pts=[(body.width(y)*.97+e*.4,y+e*(y-ys[0])/(yF-ys[0])) for y in ys]; pts=pts+[(0,yF+e*1.15)]
        poly=[(x,y) for x,y in pts]+[(-x,y) for x,y in pts[:-1][::-1]]; B.obj(prism(poly,zf-.012,zf+.012,'carbon','xy',.004))
        ya,yb=w['yf']-c['arch']-.03,w['yr']+c['archr']+.03; ys=np.linspace(yb,ya,10)
        for sg in (-1,1):
            q=[(sg*(body.f[1](y)+.035),y) for y in ys]+[(sg*(body.f[1](y)-.12),y) for y in ys[::-1]]; q=q if sg>0 else q[::-1]
            z=c['body'][5][1]; B.obj(prism(q,z-.012,z+.014,'carbon','xy',.004))
    if c['diffuser']:
        z=c['body'][-1][1]
        B.obj(prism([(yB+.02,z-.0),(yB+.02,z-.03),(yB+.55,z-.17),(yB+.55,z-.14)],-.66,.66,'carbon'))
        for i in range(5):
            x=-.5+.25*i; B.obj(prism([(yB+.0,z-.005),(yB+.0,z-.085),(yB+.45,z-.19),(yB+.5,z-.12)],x-.006,x+.006,'carbon'))
    for (x,z,r) in c['exhaust']:
        yy=yB-.03 if name!='falco' else yB-.02
        if c.get('cladding') or c.get('wire'): yy=yB+(.20 if c.get('wire') else .02)
        o=lathe([(r*.80,.18),(r*.80,-.0),(r*.9,-.012),(r,.0),(r,.22)],'chrome',24,'y',['gap','chrome','chrome','chrome']); o.location=(x,yy,z); bpy.context.view_layer.update(); B.obj(o); B.obj(cyl((x,yy+.10,z),r*.8,.01,'gap','y',20))
    # wings
    W=c['wing']
    def foil(y0,z0,ch,th,wd,m,tilt=.12,bev=.006):
        pr=[(0,0),(-.15,.62),(-.4,.95),(-.7,.6),(-1,.12),(-1,0),(-.6,-.18),(-.2,-.32)]; ca,sa=math.cos(tilt),math.sin(tilt)
        pts=[(y0+(a*ch*ca - b*th*sa*0),z0+b*th+(-a)*ch*sa) for a,b in pr]; B.obj(prism(pts,-wd,wd,m,'yz',.004))
    if W=='active':
        foil(-1.92,.985,.30,.035,.80,'carbon',.10)
        for sg in (-1,1): B.obj(prism([(-1.98,.80),(-2.12,.80),(-2.12,1.00),(-2.03,1.00)],sg*.52-.012,sg*.52+.012,'gloss')); B.obj(prism([(-1.90,.955),(-2.24,.955),(-2.26,1.045),(-1.95,1.005)],sg*.80-.008,sg*.80+.008,'paint',bev=.004))
    elif W=='gt':
        foil(-1.90,1.255,.33,.035,.88,'carbon',.13)
        for sg in (-1,1):
            B.obj(prism([(-1.90,.90),(-2.08,.90),(-2.12,1.27),(-1.98,1.27)],sg*.50-.010,sg*.50+.010,'gloss')); B.obj(prism([(-1.86,1.18),(-2.28,1.18),(-2.28,1.37),(-1.92,1.30)],sg*.88-.008,sg*.88+.008,'paint',bev=.004))
    elif W=='duck':
        B.obj(prism([(yB+.30,.935),(yB+.02,.93),(yB-.045,1.03),(yB-.03,1.035),(yB+.10,.975)],-.78,.78,'paint','yz',.008,3))
    elif W=='roof':
        foil(-1.60,1.40,.36,.045,.60,'paint',.02)
        for sg in (-1,1): B.obj(prism([(-1.66,1.18),(-1.86,1.10),(-1.97,1.42),(-1.62,1.42)],sg*.60-.012,sg*.60+.012,'gloss',bev=.004))
    if c.get('scoop'):
        y=1.45 if name=='bisonte' else 1.35; z=body.top(y); B.obj(prism([(y+.20,z+.015),(y+.20,z+.055),(y+.10,z+.075),(y-.25,z+.045),(y-.40,z+.012)],-.20,.20,'paint' if not c.get('stripes') else 'gloss','yz',.014,3)); B.obj(box((0,y+.200,z+.037),(.34,.012,.026),'gap'))
    if c.get('hoodvent'):
        for sg in (-1,1):
            for i in range(4):
                y=1.62-.075*i; B.obj(box((sg*.30,y,body.top(y)+.004),(.22,.045,.012),'gloss',.004,rot=(.25,0,0)))
    if c.get('flaps'):
        for y in (w['yf']-.41,w['yr']-.41):
            for sg in (-1,1): B.obj(box((sg*.80,y,.23),(.24,.012,.26),'plastic',.003))
    if c.get('rack'):
        zt=max(r[4] for r in c['canopy'])+.075
        for sg in (-1,1): B.obj(tube([(sg*.60,.10,zt-.07),(sg*.60,.06,zt),(sg*.60,-1.75,zt),(sg*.60,-1.80,zt-.07)],.018,'gloss',8))
        for i in range(8): B.obj(tube([(-.60,-.05-.235*i,zt),(.60,-.05-.235*i,zt)],.012,'gloss',6))
        B.obj(box((0,.16,zt+.0),(1.05,.05,.085),'gloss',.012)); 
        for i in range(8): B.obj(cyl((-.455+.13*i,.188,zt),.030,.012,'drl','y',14))
        o=lathe([(.14,-.12),(.40,-.13),(.45,-.08),(.452,.08),(.40,.13),(.24,.12),(.235,0),(.0,0)],'rubber',40,'z',['rubber']*5+['rim']*2); o.location=(0,-1.25,zt+.13); bpy.context.view_layer.update(); B.obj(o)
        B.obj(box((-.28,-.45,zt+.13),(.40,.55,.22),'plastic',.03)); B.obj(box((.28,-.42,zt+.12),(.34,.48,.20),'caliper',.03))
        B.obj(tube([(.80,.98,1.15),(.86,.95,1.45),(.86,.90,2.05)],.03,'plastic',10)); B.obj(box((.86,.92,2.10),(.09,.13,.13),'plastic',.02))
        for sg in (-1,1): B.obj(tube([(sg*.93,.92,.44),(sg*.98,.80,.40),(sg*.98,-.82,.40),(sg*.93,-.92,.44)],.035,'plastic',10))
    if c.get('bullbar'):
        for sg in (-1,1): B.obj(tube([(sg*.42,2.24,.60),(sg*.42,2.42,.66),(sg*.40,2.44,1.02),(sg*.34,2.36,1.12)],.028,'gloss',10))
        B.obj(tube([(-.34,2.36,1.12),(.34,2.36,1.12)],.028,'gloss',10)); B.obj(tube([(-.42,2.44,.85),(.42,2.44,.85)],.022,'gloss',8))
        B.obj(box((0,2.33,.64),(1.62,.20,.17),'plastic',.04,seg=3)); B.obj(box((0,-2.34,.66),(1.62,.18,.15),'plastic',.04,seg=3)); B.obj(prism([(2.40,.53),(2.20,.44),(1.95,.44),(1.95,.47),(2.18,.47),(2.38,.56)],-.42,.42,'alu'))
        for sg in (-1,1): B.obj(cyl((sg*.24,2.455,.98),.075,.05,'gloss','y',24,bev=.006)); B.obj(cyl((sg*.24,2.483,.98),.062,.008,'drl','y',24))
    if c.get('bumper'):
        for yy,sg,z,wd in ((yF-.02,1,.40,.60),(yB+.03,-1,.42,.62)):
            pts=[(x,yy+sg*(.055-.32*(abs(x)/wd)**2.6*.8),z) for x in np.linspace(-wd,wd,17)]
            o=tube(pts,.026,'chrome',12); o.scale=(1,1,1); B.obj(o)
            for x in (-.22,.22): B.obj(box((x,yy+sg*.06,z),(.035,.05,.13),'chrome',.014,seg=3))
        for sg in (-1,1):
            ys=np.linspace(-.80,.84,14); B.obj(tube([(sg*(body.side_x(y,.30)+.004),y,.30) for y in ys],.008,'chrome',6))
    B.finish(root); G.finish(root)
    # driver & steering wheel as separate, hideable objects
    D=Builder('driver'); x=-.36; z=seatz; hh=min(z+.70,zt-.17)
    D.obj(ellipsoid((x,yS-.13,z+.27),(.19,.13,.27),'suit')); D.obj(ellipsoid((x,yS-.10,hh),(.125,.145,.135),'helmet')); D.obj(ellipsoid((x,yS-.055,hh-.005),(.112,.115,.062),'gloss'))
    for sg in (-1,1): D.obj(tube([(x+sg*.18,yS-.12,z+.42),(x+sg*.24,yS+.12,z+.27),(x+sg*.14,dy-.27,dz+.0)],[.055,.045,.035],'suit',8)); D.obj(ellipsoid((x+sg*.14,dy-.26,dz+.01),(.04,.05,.045),'gloss',2)); D.obj(tube([(x+sg*.09,yS+.02,z+.10),(x+sg*.12,yS+.40,z+.18),(x+sg*.10,yS+.72,z-.02)],[.085,.07,.05],'suit',8))
    D.finish(root)
    ST=Builder('steer'); ST.obj(tube([(.165*math.cos(a),0,.165*math.sin(a)) for a in np.linspace(0,2*math.pi,24,endpoint=False)],.014,'interior',8,True)); ST.obj(box((0,0,0),(.30,.02,.035),'interior',.006)); ST.obj(cyl((0,0,0),.05,.03,'gloss','y',16)); ST.obj(box((0,0,-.08),(.03,.02,.15),'interior',.006))
    o=ST.finish(root); o.location=(-.36,dy-.27,dz+.0); o.rotation_euler=(-.35,0,0)
    if wheels:
        rm=w.get('rim_mat','rim')
        for nm,y,sg,R,Wd,rr,tr,fr_ in (('wheel_FL',w['yf'],-1,w['R'],w['W'],w['rim'],w['track'],1),('wheel_FR',w['yf'],1,w['R'],w['W'],w['rim'],w['track'],1),('wheel_RL',w['yr'],-1,w['Rr'],w['Wr'],w['rimr'],w['trackr'],0),('wheel_RR',w['yr'],1,w['Rr'],w['Wr'],w['rimr'],w['trackr'],0)):
            wheel(nm,R,Wd,rr,w['style'],rm,root,(sg*tr,y,R),sg,c.get('offroad',False)); caliper(nm.replace('wheel','cal'),rr,root,(sg*(tr+.0),y,R),sg)
    return root

def render(path,cam,look,res=(800,450),samples=10,lens=42):
    sc=bpy.context.scene; sc.render.engine='CYCLES'; sc.cycles.samples=samples; sc.cycles.use_denoising=True; sc.render.resolution_x,sc.render.resolution_y=res; sc.cycles.max_bounces=5
    w=bpy.data.worlds.new('w'); sc.world=w
    try: w.use_nodes=True
    except Exception: pass
    nt=w.node_tree; bg=[n for n in nt.nodes if n.type=='BACKGROUND'][0]
    t=nt.nodes.new('ShaderNodeTexCoord'); g=nt.nodes.new('ShaderNodeSeparateXYZ'); r=nt.nodes.new('ShaderNodeValToRGB'); nt.links.new(t.outputs['Generated'],g.inputs[0]); nt.links.new(g.outputs[2],r.inputs[0]); nt.links.new(r.outputs[0],bg.inputs[0])
    e=r.color_ramp.elements; e[0].position=.0; e[0].color=(.10,.09,.08,1); e[1].position=1; e[1].color=(.12,.25,.6,1)
    for p,col in ((.495,(.12,.10,.08,1)),(.505,(.9,.85,.8,1)),(.62,(.45,.6,.9,1))): x=e.new(p); x.color=col
    if not bpy.data.objects.get('gnd'):
        bpy.ops.mesh.primitive_plane_add(size=60); o=bpy.context.object; o.name='gnd'; m=bpy.data.materials.new('g'); 
        try: m.use_nodes=True
        except Exception: pass
        m.node_tree.nodes['Principled BSDF'].inputs['Base Color'].default_value=(.18,.18,.18,1); o.data.materials.append(m)
        l=bpy.data.lights.new('s','SUN'); l.energy=3.5; l.angle=.02; lo=bpy.data.objects.new('s',l); lo.rotation_euler=(.8,.25,.6); bpy.context.collection.objects.link(lo)
        cd=bpy.data.cameras.new('c'); co=bpy.data.objects.new('cam',cd); bpy.context.collection.objects.link(co); sc.camera=co
    co=sc.camera; co.data.lens=lens; co.location=cam; co.rotation_euler=(Vector(look)-Vector(cam)).to_track_quat('-Z','Y').to_euler(); sc.render.filepath=path; sc.view_settings.view_transform='AgX'
    bpy.ops.render.render(write_still=True)
if __name__=='__main__':
    a=sys.argv[1:]; names=[x for x in a if x in CARS] or list(CARS)
    for n in names:
        import time; t=time.time(); build(n,CARS[n]); tr=sum(len(o.data.polygons) for o in bpy.data.objects if o.type=='MESH'); print(n,'tris',tr,round(time.time()-t,1),'s',flush=True)
        if 'render' in a:
            d=os.environ.get('RD','/tmp/x'); 
            render(f'{d}/{n}_f.png',(3.9,5.2,1.55),(0,.15,.55)); render(f'{d}/{n}_r.png',(-3.6,-5.4,1.8),(0,-.1,.55))
            if 'side' in a: render(f'{d}/{n}_s.png',(8,0,.9),(0,0,.6))
        if 'export' in a: 
            for nm in ('gnd','s','cam'):
                o=bpy.data.objects.get(nm); 
                if o: bpy.data.objects.remove(o)
            bpy.ops.export_scene.gltf(filepath=os.path.join(OUT,n+'.glb'),export_apply=True,export_yup=True,export_animations=False,export_tangents=False)
