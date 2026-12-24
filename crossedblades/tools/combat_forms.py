"""Who fights how. Loaded by combat_animations.py."""
D = dict


def build(m):
    S, form, common, free, blow = m.Style, m.form, m.common, m.free, m.blow
    dash, roar, ground, hold, cero, write = m.dash, m.roar, m.ground, m.hold, m.cero, m.write
    I = 'animation.ichigo.'; M = 'animation.mirror.'

    def ich(n, st, moves, special=None, heavy=None, has=()):
        """the file wants every clip; moves a form cannot do still get a sensible body"""
        c = common(st, moves); c['burst'] = [(12, 'O')]; c['cero'] = [(16, 'T')]
        sp = D(dash=dash(st), burst=roar(st), cero=cero(st, m.HAND)); sp.update(special or {})
        for k in moves: sp.pop(k, None) if k not in (special or {}) else None
        for k in ('burst', 'cero'):
            if k in sp and k in c: c.pop(k)
        c.pop('dash', None)
        form(I, st, c, sp, heavy); write('ichigo_%d' % n, I)

    # ---- 11 Kurosaki: karate and bad manners. Fists open the way, the legs do the work
    G11 = D(ra=(-40, 0, -16), rf=-112, la=(-64, 0, 14), lf=-86)
    k = S(1, 1, .5, free=D(la=(-50, 0, 24), lf=-96), guard=G11, flap=.7)
    ich(11, k, D(slash1=[(4, '-P')], slash2=[(4, 'KF')], slash3=[(7, 'KR')], slash4=[(5, 'KN')], slash5=[(9, 'KB')], counter=[(7, 'KU')], smash=[(13, 'KA')], lunge=[(6, 'KJ')],
                 flurry=[(4, '-P'), (8, 'P'), (12, 'KF'), (16, '-P'), (20, 'KS')], burst=[(12, 'SH')], signature=[(6, 'UP'), (12, 'KS')], wave=[(8, 'KS')], cross=[(8, 'P'), (11, '-P')], ultimate=[(23, 'KA')]))

    # ---- 12 Shinigami: a sword as tall as he is and no lessons. Everything with both hands and all his weight
    k = S(1.15, 1, .9, two=True, flap=.9, hold=.7)
    def shield(n): free(n, 24, k, [(2, D(k.legs('w', True), **m.KIND['B'][0])), (6, D(k.legs('w', True), **m.KIND['B'][0])), (8, D(k.legs('w', True), **{**m.KIND['O'][0], 'la': (-184, 20, -14), 'lf': -66})), (10, D(k.legs('c', True), **{**m.KIND['O'][1], 'la': (-74, 20, -12), 'lf': -16})), (12, D(k.legs('f', True), **{**m.KIND['O'][2], 'la': (-34, 20, -12), 'lf': -18})), (18, D(body=(48, 6, 0)))])
    ich(12, k, D(slash1=[(4, 'R')], slash2=[(4, 'L')], slash3=[(7, 'O')], slash4=[(5, 'U')], slash5=[(9, 'SP')], counter=[(7, 'B')], smash=[(13, 'O')], lunge=[(6, 'B')]), D(signature=shield, burst=ground(k)))

    # ---- 13 Shikai: a cleaver without a guard; swings from the shoulder, kicks when it is stuck, throws it on its cloth
    k = S(1.1, 1, .8, flap=1.1); two = S(1.1, 1, 1, two=True, flap=1.2, hold=.75)
    ich(13, k, D(slash1=[(4, 'R')], slash2=[(4, 'KS')], slash3=[(7, 'SP')], slash4=[(5, 'U')], slash5=[(9, 'SO')], counter=[(7, 'H')], smash=[(13, 'O')], lunge=[(6, 'T')], wave=[(8, 'U')], signature=[(12, 'O')]), D(burst=ground(k)), heavy=D(wave=two, smash=two, signature=two))

    # ---- 14 Bankai: thin blade, one hand, never where he was
    k = S(1, .9, .7, flap=1.5, free=D(la=(34, 0, 44), lf=-20), hold=.35); F5 = [(4, 'H'), (8, 'SP'), (12, 'UL'), (16, 'R'), (20, 'T')]
    ich(14, k, D(slash1=[(4, 'H')], slash2=[(4, 'UL')], slash3=[(7, 'SP')], slash4=[(5, 'T')], slash5=[(4, 'R'), (9, 'SP')], counter=[(7, 'SP')], smash=[(13, 'SO')], lunge=[(6, 'T')], flurry=F5, wave=[(8, 'H')], signature=[(10, 'H')], burst=[(9, 'H'), (12, 'SP'), (16, 'O')]),
        D(dash=dash(k, D(ra=(-60, 30, 0), rf=-30, sw=(70, -60, 0)), 54)))

    # ---- 15 the mask: low, crooked, and it enjoys this
    k = S(1.35, 1.1, 1.25, flap=1.4, shake=.9, free=D(la=(40, 0, 62), lf=-70), guard=D(body=(34, -20, 0), head=(-30, 14, 14), ra=(24, 0, -54), rf=-40), hold=.4)
    def pull(n): free(n, 24, k, [(3, D(k.legs('w', True), **m.KIND['CL'][0])), (6, D(k.legs('f', True), **{**m.HAND, 'body': (24, -40, 0)})), (9, D(k.legs('w', True), body=(-10, 40, 0), head=(0, -34, 10), la=(20, 0, 50), lf=-120, ra=(-60, -50, -60), rf=-60, sw=(74, 30, 0))), (12, D(k.legs('w', True), **m.KIND['H'][0])), (14, D(k.legs('c', True), **m.KIND['H'][1])), (16, D(k.legs('f', True), **m.KIND['H'][2]))])
    ich(15, k, D(slash1=[(4, 'U')], slash2=[(4, 'CL')], slash3=[(7, 'SP')], slash4=[(5, 'H')], slash5=[(5, 'L'), (9, 'O')], counter=[(7, 'CL')], smash=[(13, 'SO')], lunge=[(6, 'T')], flurry=[(4, 'R'), (8, 'CL'), (12, 'U'), (16, 'SP'), (20, 'O')], wave=[(8, 'H')]),
        D(signature=pull, burst=roar(k), dash=dash(k, D(la=(60, 0, 60)), 62)))

    # ---- 16 Vasto Lorde: no stance, no hurry, no mercy
    k = S(.5, .75, .15, flap=1, free=D(la=(8, 0, 22), lf=-30), guard=D(head=(8, 0, 0), ra=(8, 0, -20), rf=-24), hold=.7)
    big = S(1, 1, .7, flap=1.3, free=D(la=(20, 0, 40), lf=-50))
    ich(16, k, D(slash1=[(4, 'FL')], slash2=[(4, 'CL')], slash3=[(7, 'O')], slash4=[(5, 'KF')], slash5=[(9, 'H')], counter=[(7, 'PM')], smash=[(13, 'KA')], lunge=[(6, 'T')], flurry=[(4, 'CL'), (8, 'FL'), (12, '-CL'), (16, 'H'), (20, 'O')], wave=[(8, 'L')]),
        D(signature=roar(big, 10), burst=roar(big, 12, shake=2), cero=cero(big, D(body=(26, 0, 0), head=(-20, 0, 0), ra=(20, 0, -34), rf=-30, la=(20, 0, 34), lf=-30)), dash=dash(k, D(ra=(10, 0, -20), la=(10, 0, 20)), 20)), heavy=D(slash5=big, wave=big))

    # ---- 17 Dangai: he has already won. An open hand is enough for most of it
    k = S(.4, .6, .12, flap=.9, free=D(la=(5, 0, 11), lf=-14), guard=D(ra=(5, 0, -12), rf=-14, head=(3, 0, 0)), hold=.7); full = S(.9, 1, .5, flap=1.3, free=D(la=(8, 0, 20), lf=-20), hold=.75)
    ich(17, k, D(slash1=[(4, 'FL')], slash2=[(4, 'H')], slash3=[(7, 'U')], slash4=[(5, 'PM')], slash5=[(9, 'O')], counter=[(7, 'PM')], smash=[(13, 'O')], lunge=[(6, 'PM')], flurry=[(4, 'FL'), (8, 'H'), (12, 'L'), (16, 'U'), (20, 'O')], wave=[(8, 'H')], signature=[(14, 'O')]),
        D(burst=hold(k, m.UPHAND, 12), dash=dash(k, D(ra=(8, 0, -16), rf=-14, la=(8, 0, 16), lf=-14), 14)), heavy=D(wave=full, signature=full, smash=full, slash5=full))

    # ---- 18 Mugetsu: he hangs in the air and moves one arm
    k = S(.55, .8, .1, air=True, flap=1.3, free=D(la=(8, 0, 16), lf=-10), guard=D(ra=(14, 0, -22), rf=-8, head=(8, 0, 0)), hold=.8)
    def getsu(n): free(n, 40, k, [(8, D(body=(4, -20, 0), head=(4, 20, 0), ra=(20, 0, -50), rf=-6, sw=(70, 0, 0))), (18, D(body=(-8, -34, 0), head=(6, 34, 0), ra=(-150, 0, -60), rf=-10, sw=(50, 0, 0))), (21, D(body=(-12, -38, 0), ra=(-172, 0, -50))), (23, D(body=(16, 14, 0), head=(-6, -12, 0), ra=(-84, 6, 0), rf=-2, sw=(82, 0, 0))), (25, D(body=(22, 44, 0), head=(-8, -40, 0), ra=(-34, 44, 18), rf=-6)), (33, D(body=(20, 42, 0)))])
    ich(18, k, D(slash1=[(4, 'H')], slash2=[(4, 'L')], slash3=[(7, 'O')], slash4=[(5, 'UL')], slash5=[(9, 'SP')], counter=[(7, 'PM')], smash=[(13, 'O')], lunge=[(6, 'T')], flurry=[(4, 'FL'), (8, 'H'), (12, 'L'), (16, 'U'), (20, 'O')], wave=[(8, 'R')], signature=[(15, 'O')]), D(ultimate=getsu, burst=hold(k, m.UPHAND, 12)))

    # ---- 19 the badge: skates in on his heels, kicks, and flings the wheel off his palm
    k = S(1, 1, .8, flap=1, free=D(la=(30, 0, 40), lf=-50), guard=D(ra=(-50, 0, -20), rf=-70), hold=.4)
    def fling(c): return lambda n: free(n, m.LEN[n], k, [(c * .5, D(k.legs('w', True), body=(4, -54, 0), head=(0, 50, 0), ra=(-60, -50, -50), rf=-110, sw=(82, 0, 0), la=(-60, 0, 20), lf=-30)), (c - 1, D(k.legs('w', True), body=(0, -60, 0))), (c + .5, D(k.legs('c', True), body=(18, 44, 0), head=(-6, -42, 0), ra=(-92, 4, 0), rf=-2, la=(40, 0, 40), lf=-60)), (c + 7, D(ra=(-90, 14, 0), body=(20, 48, 0)))])
    ich(19, k, D(slash1=[(4, 'KS')], slash2=[(4, 'R')], slash3=[(7, 'KB')], slash4=[(5, 'KU')], slash5=[(4, 'L'), (9, 'KA')], counter=[(7, 'P')], smash=[(13, 'KA')], lunge=[(6, 'KJ')], flurry=[(4, 'KF'), (8, 'H'), (12, 'KS'), (16, 'L'), (20, 'KR')], wave=[(8, 'H')]), D(signature=fling(6), burst=roar(k, up=True), dash=dash(k, D(rl=(20, 0, -8), rs=20, ll=(-40, 0, 8), ls=50), 24)))

    # ---- 20 Fullbring complete: armour, a running charge, and one hand that stops things
    k = S(1.15, 1, 1.05, flap=1, free=D(la=(-40, 0, 30), lf=-90), guard=D(body=(18, -22, 0)), hold=.5); h = S(1.2, 1, 1.1, two=True, hold=.7)
    def three(n): blow(n, 24, k, [(5, 'H'), (11, 'UL'), (17, 'O')])
    ich(20, k, D(slash1=[(4, 'H')], slash2=[(4, 'P')], slash3=[(7, 'U')], slash4=[(5, 'SP')], slash5=[(9, 'O')], counter=[(7, 'PM')], smash=[(13, 'O')], lunge=[(6, 'SH')], flurry=[(4, 'H'), (8, 'L'), (12, 'KF'), (16, 'U'), (20, 'O')], wave=[(8, 'R')], burst=[(9, 'H'), (12, 'L'), (16, 'O')]), D(signature=three), heavy=D(slash5=h, smash=h, wave=h))

    # ---- 21 two Zangetsu: the big one cuts, the short one leads
    k = S(1, 1, .8, flap=1.1, free=D(la=(-30, 0, 24), lf=-60, os=(74, 10, 0)), hold=.45)
    ich(21, k, D(slash1=[(4, 'R')], slash2=[(4, '-T')], slash3=[(7, 'X')], slash4=[(5, '-U')], slash5=[(9, 'SS')], counter=[(7, 'XO')], smash=[(13, 'DD')], lunge=[(6, 'TT')], flurry=[(4, 'R'), (8, '-R'), (12, 'XO'), (16, 'SS'), (20, 'X')], wave=[(8, '-T')], cross=[(8, 'XO'), (11, 'X')], signature=[(6, 'H'), (11, '-H'), (17, 'X')], burst=[(12, 'SS'), (16, 'XO')]))

    # ---- 22 the half-mask: the same swords, twice the weight, and a horn
    k = S(1.25, 1.05, 1, flap=1.3, shake=.4, free=D(la=(10, 0, 44), lf=-50, os=(74, 10, 0)), guard=D(body=(20, -16, 0), head=(-16, 12, 0)), hold=.5)
    def hornsig(n): free(n, 24, k, [(4, D(m.HORN, body=(14, 0, 0))), (7, m.HORN), (8.5, D(m.HORN, body=(26, 0, 0))), (12, D(k.legs('w', True), **m.KIND['X'][0])), (15, D(k.legs('c', True), **m.KIND['X'][1])), (17, D(k.legs('f', True), **m.KIND['X'][2]))])
    ich(22, k, D(slash1=[(4, 'O')], slash2=[(4, '-H')], slash3=[(7, 'DD')], slash4=[(5, 'XO')], slash5=[(5, 'R'), (9, 'SS')], counter=[(7, '-PM')], smash=[(13, 'DD')], lunge=[(6, 'TT')], flurry=[(4, 'H'), (8, '-H'), (12, 'X'), (16, 'XO'), (20, 'DD')], wave=[(8, 'R')], cross=[(8, 'XO'), (11, 'X')]), D(signature=hornsig, cero=cero(k, m.HORN), burst=[None] and (lambda n: blow(n, 24, k, [(12, 'SS')]))))

    # ---- 23 the true Bankai: few blows, each of them meant
    k = S(1, 1, .75, two=True, flap=1.1, hold=.8); o = S(.9, .9, .6, flap=1.1, free=D(la=(10, 0, 22), lf=-24), hold=.7)
    def moon(n): free(n, 40, k, [(6, D(body=(4, 0, 0), ra=(-70, -18, 14), rf=-50, la=(-70, 18, -14), lf=-50, sw=(20, 0, 0))), (14, D(k.legs('w', True), body=(-26, -10, 0), head=(10, 8, 0), ra=(-186, -10, 10), rf=-40, la=(-186, 16, -10), lf=-48, sw=(0, 0, 0))), (21, D(body=(-32, -10, 0))), (23, D(k.legs('c', True), body=(38, 4, 0), head=(-24, 0, 0), ra=(-72, -8, 8), rf=-4, la=(-72, 18, -10), lf=-12, sw=(82, 0, 0))), (25, D(k.legs('f', True), body=(54, 6, 0), head=(-34, 0, 0), ra=(-32, -8, 8), la=(-32, 18, -10))), (34, D(body=(50, 6, 0)))], shake=.5)
    ich(23, k, D(slash1=[(4, 'R')], slash2=[(4, 'H')], slash3=[(7, 'O')], slash4=[(5, 'UL')], slash5=[(9, 'SP')], counter=[(7, 'B')], smash=[(13, 'O')], lunge=[(6, 'T')], flurry=[(4, 'R'), (8, 'L'), (12, 'U'), (16, 'H'), (20, 'O')], wave=[(8, 'R')], cross=[(8, 'R'), (11, 'UL')], signature=[(14, 'O')], burst=[(12, 'SP')]), D(ultimate=moon), heavy=D(slash2=o, slash4=o, lunge=o, burst=o))

    # ---- 24 Blood Chains: the horned one drags his sword and lets the chains do the talking
    k = S(1.1, 1, .9, flap=1.4, shake=.5, free=D(la=(30, 0, 54), lf=-60), guard=D(body=(24, -14, 0), head=(-18, 10, 0), ra=(30, 0, -34), rf=-14), hold=.55)
    def lash(n): free(n, 24, k, [(4, D(k.legs('w', True), **m.KIND['CL'][0])), (9, D(k.legs('c', True), **m.KIND['CL'][1])), (11, D(**m.KIND['CL'][2])), (14, D(k.legs('w', False), **m.KIND['R'][0])), (16, D(k.legs('c', False), **m.KIND['R'][1])), (18, D(**m.KIND['R'][2]))])
    def night(n): free(n, 40, k, [(6, dict(m.ROAR0)), (12, D(k.legs('w', True), body=(-14, -56, 0), head=(4, 52, 0), ra=(-60, -50, -70), rf=-50, sw=(74, 30, 0), la=(-60, 20, 0), lf=-40)), (21, D(body=(-18, -64, 0))), (23, D(k.legs('c', True), body=(18, 10, 0), head=(-6, -8, 0), ra=(-88, 0, 0), rf=-2, sw=(82, 0, 0), la=(40, 0, 60))), (25, D(k.legs('f', True), body=(24, 62, 0), head=(-10, -56, 0), ra=(-70, 58, 24), rf=-10)), (34, D(body=(24, 60, 0)))], shake=1)
    ich(24, k, D(slash1=[(4, 'H')], slash2=[(4, 'CL')], slash3=[(7, 'O')], slash4=[(5, 'U')], slash5=[(5, 'L'), (9, 'SP')], counter=[(7, 'PM')], smash=[(13, 'SO')], lunge=[(6, 'T')], flurry=[(4, 'H'), (8, 'CL'), (12, 'U'), (16, 'SP'), (20, 'O')], wave=[(8, 'R')], cross=[(8, 'H'), (11, 'UL')]), D(signature=lash, ultimate=night, burst=roar(k, up=True), cero=cero(k, m.HORN)))

    # ---- the guardian of mirrors: a fencer
    k = S(.8, .9, .7, flap=1, free=D(la=(30, 0, 60), lf=-70), hold=.4)
    form(M, k, D(slash1=[(4, 'T')], slash2=[(4, 'L')], slash3=[(7, 'SP')], slash4=[(5, 'U')], slash5=[(5, 'H'), (9, 'T')], counter=[(7, 'UL')], smash=[(13, 'O')], lunge=[(6, 'T')], flurry=[(4, 'T'), (8, 'H'), (12, 'T'), (16, 'L'), (20, 'T')], cross=[(8, 'R'), (13, 'UL')], ultimate=[(26, 'O')]),
         D(dash=dash(k), wave=hold(k, m.HAND, 9), burst=hold(k, m.UPHAND, 12), signature=hold(k, D(m.KIND['B'][0]), 10))); write('mirror', M, 31)

    # ---- Aizen: one hand, the other never asked to help
    REST = D(la=(4, 0, 8), lf=-8); BACK = D(la=(34, -24, 6), lf=-40)
    POINT = D(body=(2, -20, 0), head=(0, 20, 0), la=(-92, -4, 0), lf=0, ra=(4, 0, -8), rf=-8)
    def az(n, st, moves, special, heavy=None, own='T'):
        c = D(slash1=[(4, 'FL')], slash2=[(4, 'H')], slash3=[(7, 'R')], slash4=[(5, 'U')], slash5=[(9, 'L')], counter=[(7, 'PM')], smash=[(13, 'O')], lunge=[(6, 'T')], flurry=[(4, 'FL'), (8, 'H'), (12, 'L'), (16, 'U'), (20, 'R')], cross=[(9, 'H'), (13, 'L')], ultimate=[(26, 'O')], wave=[(9, 'H')], grip=[(8, 'PM')])
        c.update(moves); sp = D(dash=dash(st, D(ra=(6, 0, -10), rf=-8, la=(6, 0, 10), lf=-8, rl=(10, 0, -4), rs=20, ll=(-20, 0, 4), ls=24), 8), burst=hold(st, m.UPHAND, 12), signature=hold(st, POINT, 14)); sp.update(special)
        for q in moves: sp.pop(q, None) if q not in special else None
        form(M, st, c, sp, heavy); write('mirror_%d' % n, M)
    G = D(ra=(4, 0, -9), rf=-10, head=(3, 0, 0), body=(0, 0, 0))
    k = S(.35, .5, .08, flap=.5, free=REST, guard=G, hold=.75); full = S(.7, 1, .4, flap=.9, free=REST, guard=G, hold=.8)
    show = hold(k, D(body=(0, 10, 0), head=(2, -10, 0), ra=(-70, 0, -6), rf=-40, sw=(20, 0, 0)), 14)                      # "look closely"
    catch = D(body=(0, -14, 0), head=(2, 14, 0), la=(-86, -6, 0), lf=-14, ra=(4, 0, -9), rf=-10)                      # one finger, held up
    az(41, k, D(wave=[(9, 'H')], cross=[(9, 'FL'), (13, 'R')], grip=[(8, 'PM')], counter=[(7, 'PM')]), D(signature=show, burst=hold(k, m.HAND, 12), ultimate=lambda n: free(n, 40, k, [(8, D(body=(0, 8, 0), ra=(-70, 0, -4), rf=-50, sw=(10, 0, 0))), (18, D(ra=(-72, 0, -4))), (24, D(full.legs('w', True), **m.KIND['H'][0])), (26, D(full.legs('c', True), **m.KIND['H'][1])), (28, D(full.legs('f', True), **m.KIND['H'][2])), (36, D(body=(14, 48, 0)))])))
    k = S(.45, .6, .2, flap=.9, free=BACK, guard=G, hold=.7)
    az(42, k, D(slash1=[(4, 'H')], slash2=[(4, 'T')], slash3=[(7, 'U')], slash4=[(5, 'KF')], slash5=[(9, 'SP')], wave=[(9, 'UL')], cross=[(9, 'KS'), (13, 'R')], signature=[(14, 'T')], flurry=[(4, 'T'), (8, 'T'), (12, 'H'), (16, 'L'), (20, 'T')], ultimate=[(18, 'H'), (26, 'T')]), D(burst=show))
    k = S(.25, .45, .02, flap=.5, free=REST, guard=G, hold=.85)
    raise1 = lambda n: free(n, 40, k, [(8, D(body=(0, -10, 0), head=(4, 10, 0), la=(-60, 0, 14), lf=-70)), (20, D(body=(-4, -12, 0), la=(-128, -6, 10), lf=-24)), (25, D(la=(-134, -6, 10))), (26.5, D(la=(-70, -6, 4), lf=-4, body=(4, -14, 0))), (34, D(la=(-72, -6, 4)))])
    az(43, k, D(slash1=[(4, 'PM')], slash2=[(4, 'FL')], slash3=[(7, 'H')], slash4=[(5, 'CL')], slash5=[(9, 'O')], cross=[(9, 'FL'), (13, 'PM')]), D(wave=hold(k, D(body=(-4, 0, 0), head=(-8, 0, 0)), 9, shake=.4), burst=hold(k, D(m.HAND, la=(-60, -6, 30), lf=-60), 12), signature=hold(k, D(body=(-4, 0, 0), head=(12, 0, 0), ra=(4, 0, -14), la=(4, 0, 14)), 14), ultimate=raise1))
    k = S(.6, .7, .4, flap=.7, free=D(la=(-20, 0, 14), lf=-60), guard=G, hold=.5)
    az(44, k, D(slash1=[(4, 'R')], slash2=[(4, 'L')], slash3=[(7, 'T')], slash4=[(5, 'KS')], slash5=[(9, 'U')], wave=[(9, 'T')], cross=[(9, 'R'), (13, 'L')], ultimate=[(18, 'H'), (26, 'T')]), D(burst=hold(k, m.HAND, 12), signature=show))
    k = S(.4, .7, .1, flap=1, free=REST, guard=D(G, head=(0, 0, 0)), hold=.8)
    az(45, k, D(slash1=[(4, 'H')], slash2=[(4, 'L')], slash3=[(7, 'SP')], slash4=[(5, 'T')], slash5=[(5, 'H'), (9, 'SP')], smash=[(13, 'O')], flurry=[(4, 'H'), (8, 'L'), (12, 'SP'), (16, 'H'), (20, 'SP')], cross=[(9, 'H'), (13, 'SP')], wave=[(9, 'U')], ultimate=[(12, 'H'), (19, 'L'), (26, 'SP')]), D(burst=roar(full, up=False, shake=.8), signature=hold(k, D(body=(-6, 0, 0), head=(-10, 0, 0), ra=(20, 0, -40), rf=-20, la=(20, 0, 40), lf=-20), 14, shake=.8)))
    k = S(.3, .5, .02, flap=.9, free=REST, guard=G, hold=.85)
    touch = D(body=(4, -30, 0), head=(0, 28, 0), la=(-90, -4, 0), lf=-6, ra=(6, 0, -12), rf=-10)
    az(46, k, D(slash1=[(4, 'PM')], slash2=[(4, 'CL')], slash3=[(7, '-PM')], slash4=[(5, '-CL')], slash5=[(9, 'O')], counter=[(7, 'PM')], lunge=[(6, 'PM')], flurry=[(4, 'PM'), (8, '-PM'), (12, 'CL'), (16, '-CL'), (20, 'PM')], cross=[(9, 'CL'), (13, '-CL')]), D(wave=hold(k, touch, 9), burst=hold(k, D(body=(-6, 0, 0), head=(-6, 0, 0), ra=(10, 0, -50), rf=-10, la=(10, 0, 50), lf=-10), 12), signature=hold(k, touch, 14), ultimate=raise1))
    k = S(.6, .8, .1, air=True, flap=1.2, free=D(la=(14, 0, 34), lf=-20), guard=D(G, ra=(14, 0, -30)), hold=.6)
    az(47, k, D(slash1=[(4, 'H')], slash2=[(4, 'CL')], slash3=[(7, 'U')], slash4=[(5, 'L')], slash5=[(9, 'SP')], smash=[(13, 'SO')], wave=[(9, 'R')], cross=[(9, 'H'), (13, 'SP')], grip=[(8, 'CL')]), D(burst=roar(k, up=True), signature=hold(k, D(body=(-14, 0, 0), head=(-10, 0, 0), ra=(-30, 0, -80), rf=-10, la=(-30, 0, 80), lf=-10), 14), ultimate=raise1))
    k = S(1.2, 1, .3, air=True, flap=1.4, shake=1, free=D(la=(-20, 0, 60), lf=-70), guard=D(body=(26, 0, 0), head=(-20, 0, 0), ra=(-20, 0, -60), rf=-70), hold=.4)
    az(48, k, D(slash1=[(4, 'CL')], slash2=[(4, '-CL')], slash3=[(7, 'X')], slash4=[(5, 'HB')], slash5=[(9, 'DD')], counter=[(7, 'RIP')], smash=[(13, 'DD')], lunge=[(6, 'TT')], flurry=[(4, 'CL'), (8, '-CL'), (12, 'CL'), (16, '-CL'), (20, 'RIP')], cross=[(9, 'X'), (13, 'RIP')], grip=[(8, 'X')]), D(wave=hold(k, m.HAND, 9), burst=roar(k), signature=roar(k, 14, up=True), ultimate=lambda n: free(n, 40, k, [(8, dict(m.ROAR0)), (20, D(body=(-10, 0, 0), ra=(-120, 0, -50), rf=-20, la=(-120, 0, 50), lf=-20)), (26, D(body=(30, 0, 0), head=(-20, 0, 0), ra=(-80, 14, 0), rf=-20, la=(-80, -14, 0), lf=-20)), (34, D(body=(26, 0, 0)))], shake=1.6)))
    # bound: only the right arm is free of the seals, and it does not lift the shoulder
    k = S(.15, .5, 0, flap=.2, free=D(la=(10, 26, -8), lf=(-90, 0, 0)), guard=D(G, ra=(6, 0, -8)), hold=.85)
    arm = lambda *a: D(body=(0, 6, 0), head=(4, -6, 0), ra=a, rf=-4)
    az(49, k, D(slash1=[(4, 'FL')], slash2=[(4, '-PM')], slash3=[(7, 'H')], slash4=[(5, 'KF')], slash5=[(9, 'O')], counter=[(7, '-PM')], lunge=[(6, '-PM')], smash=[(13, 'KA')], flurry=[(4, 'FL'), (8, 'H'), (12, 'L'), (16, 'FL'), (20, 'O')], cross=[(9, 'FL'), (13, 'O')], grip=[(8, '-PM')]), D(wave=hold(k, arm(-92, 0, 0), 9), burst=hold(k, arm(-20, 0, -40), 12, shake=.3), signature=hold(k, D(body=(-3, 0, 0), head=(-10, 0, 0)), 14), ultimate=lambda n: free(n, 40, k, [(10, arm(-60, 0, -10)), (22, arm(-150, 0, -14)), (26, arm(-164, 0, -14)), (35, arm(-160, 0, -14))])))

    # ---- Denji: arms are saws, and the head, and sometimes the shin
    SAW = D(la=(-20, 0, 40), lf=-20)
    k = S(1.3, 1.1, 1.0, flap=1.2, shake=.7, free=SAW, guard=D(body=(22, -10, 0), head=(-14, 0, 8), ra=(10, 0, -34), rf=-10), hold=.35)
    A = 'animation.denji.'
    def denji(p, st, moves):
        c = D(slash1=[(4, 'R')], slash2=[(4, '-R')], slash3=[(7, 'X')], slash4=[(5, 'HB')], slash5=[(9, 'KB')], counter=[(7, 'XO')], smash=[(13, 'DD')], hook=[(5, 'T'), (13, 'L')], cyclone=[(4, 'SS'), (12, 'XO'), (20, 'SS')], dive=[(10, 'KU'), (15, 'DD')], rip=[(4, 'P'), (8, '-P'), (12, 'P'), (16, '-P'), (20, 'X'), (24, 'RIP')]); c.update(moves)
        form(p, st, c, D(dash=dash(st, D(ra=(-88, -8, 6), rf=-4, la=(-88, 8, -6), lf=-4), 48)))
    denji(A, k, {})
    # and when he is only a boy: a haymaker, a headbutt, and the other thing
    h = S(1, 1, .5, flap=.6, free=D(la=(-40, 0, 20), lf=-90))
    blow('punch', 10, h, [(4, 'P')]); blow('punch_2', 10, h, [(4, 'HB')]); blow('punch_3', 10, h, [(4, 'KF')]); write('denji', A, 2)
    k = S(1.5, 1.15, 1.2, flap=1.6, shake=1.6, free=D(la=(-60, 0, 50), lf=-30), guard=D(body=(44, 0, 0), head=(-34, 0, 0), ra=(-20, 0, -44), rf=-40), hold=.25)
    denji('animation.apex.', k, D(slash1=[(4, 'X')], slash2=[(4, 'CL')], slash3=[(7, 'SS')], slash4=[(5, 'RIP')], slash5=[(4, 'R'), (9, 'DD')], counter=[(7, 'SS')], cyclone=[(4, 'SS'), (12, 'SS'), (20, 'SS')], rip=[(4, 'CL'), (8, '-CL'), (12, 'CL'), (16, '-CL'), (20, 'X'), (24, 'RIP')])); 
    m.E.ANIMS.pop('animation.apex.punch', None)
    write('apex', 'animation.apex.', 3)
