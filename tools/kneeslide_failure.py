"""A knee catch followed by a forward spill; times here are real server ticks."""
import copy,math
from hollow_kinematics import matrix,vector
from generate_rasengan import animator,player_animator,ident

def add_failure(model,sample,variant="crash"):
    groups={g['name']:g for g in model['groups']};byid={g['uuid']:g for g in model['groups']};parents={};leaves={}
    def walk(nodes,parent=None):
        for node in nodes:
            if isinstance(node,dict):parents[node['uuid']]=parent;walk(node['children'],node['uuid'])
            else:leaves[node]=parent
    walk(model['outliner'])
    clip=copy.deepcopy(next(a for a in model['animations'] if a['name']=='kneeslide'))
    name='kneeslide_fail'+({'crash':'','land':'_land','trip':'_trip'}[variant]);clip['name']=name;clip['uuid']=ident('animation/'+name);clip['length']=72/20
    def channel(bone,ch):
        return [(k['time'],tuple(float(k['data_points'][0][c])for c in 'xyz'))for k in clip['animators'].get(groups[bone]['uuid'],{}).get('keyframes',[])if k['channel']==ch]
    # Keep the successful run and first five ticks of sliding byte-for-byte.
    poses={}
    for right in [True,False]:
        side=1 if right else -1
        arm='pra_right_arm'if right else 'pla_left_arm'
        forearm='prfa_right_forearm'if right else 'plfa_left_forearm'
        thigh='prl_right_leg'if right else 'pll_left_leg'
        shin='prfl_right_foreleg'if right else 'plfl_left_foreleg'
        poses[arm]=[(22,(-100,0,18*side)),(26,(-50,0,15*side)),(30,(-35,0,12*side)),(34,(-90,0,20*side)),(38,(-65,0,22*side)),(42,(-65,0,22*side)),(50,(-35,0,12*side)),(60,(8,0,6*side)),(72,(0,0,0))]
        poses[forearm]=[(22,(-15,0,0)),(26,(-95,0,0)),(30,(-105,0,0)),(34,(-45,0,0)),(38,(-65,0,0)),(42,(-65,0,0)),(52,(-35,0,0)),(64,(-10,0,0)),(72,(0,0,0))]
        poses[thigh]=[(23,(-12,0,6*side)),(27,(-95,0,8*side)),(31,(-110,0,8*side)),(35,(-65,0,8*side)),(38,(-55,0,10*side)),(42,(-55,0,10*side)),(52,(-30,0,8*side)),(64,(-8,0,4*side)),(72,(0,0,0))]
        poses[shin]=[(23,(80,0,0)),(27,(115,0,0)),(31,(130,0,0)),(35,(95,0,0)),(38,(110,0,0)),(42,(110,0,0)),(52,(60,0,0)),(64,(16,0,0)),(72,(0,0,0))]
    poses['pw_waist']=[(23,(10,0,0)),(27,(20,0,0)),(31,(20,0,0)),(35,(15,0,0)),(38,(25,0,0)),(42,(25,0,0)),(52,(12,0,0)),(64,(0,0,0)),(72,(0,0,0))]
    poses['h_ph_head']=[(23,(-8,0,0)),(27,(8,0,0)),(31,(8,0,0)),(35,(-8,0,0)),(38,(-15,0,0)),(52,(-8,0,0)),(64,(0,0,0)),(72,(0,0,0))]
    if variant=="crash":
        # Keep tumbling after the revolution: no successful feet-first landing or recovery.
        for bone,keys in poses.items():
            keys[:]=[(t,v)for t,v in keys if t<38]
            if bone in ['pra_right_arm','pla_left_arm']:
                side=1 if bone=='pra_right_arm'else -1
                keys.extend([(38,(-105,0,22*side)),(42,(-135,0,25*side)),(46,(-150,0,25*side)),(72,(-150,0,25*side))])
            elif 'forearm' in bone:keys.extend([(38,(-20,0,0)),(42,(-65,0,0)),(46,(-80,0,0)),(72,(-80,0,0))])
            elif bone in ['prl_right_leg','pll_left_leg']:
                side=1 if bone=='prl_right_leg'else -1
                keys.extend([(38,(-35,0,10*side)),(42,(-10,0,12*side)),(46,(0,0,12*side)),(72,(0,0,12*side))])
            elif 'foreleg' in bone:keys.extend([(38,(65,0,0)),(42,(25,0,0)),(46,(12,0,0)),(72,(12,0,0))])
            elif bone=='pw_waist':keys.extend([(38,(8,0,0)),(46,(0,0,0)),(72,(0,0,0))])
            else:keys.extend([(38,(-12,0,0)),(46,(-18,0,0)),(72,(-18,0,0))])
    elif variant=="trip":
        for bone,keys in poses.items():
            keys[:]=[(t,v)for t,v in keys if t<23]
            if bone in ['pra_right_arm','pla_left_arm']:
                side=1 if bone=='pra_right_arm'else -1
                keys.extend([(24,(-115,0,22*side)),(29,(-135,0,25*side)),(34,(-150,0,25*side)),(72,(-150,0,25*side))])
            elif 'forearm' in bone:keys.extend([(24,(-15,0,0)),(30,(-65,0,0)),(34,(-80,0,0)),(72,(-80,0,0))])
            elif bone in ['prl_right_leg','pll_left_leg']:
                side=1 if bone=='prl_right_leg'else -1
                keys.extend([(23,(-12,0,6*side)),(27,(-8,0,9*side)),(34,(0,0,12*side)),(72,(0,0,12*side))])
            elif 'foreleg' in bone:keys.extend([(23,(80,0,0)),(27,(35,0,0)),(34,(12,0,0)),(72,(12,0,0))])
            elif bone=='pw_waist':keys.extend([(23,(8,0,0)),(30,(0,0,0)),(72,(0,0,0))])
            else:keys.extend([(23,(-8,0,0)),(34,(-18,0,0)),(72,(-18,0,0))])
    for bone,keys in poses.items():
        old=channel(bone,'rotation');start=sample(old,19/20)if old else [0,0,0]
        # Pose tables use forward-negative X; player_animator converts to rig coordinates.
        keys=[(19/20,(-start[0],start[1],start[2]))]+[(t/20,v)for t,v in keys]
        track=player_animator(groups[bone],keys)
        track['keyframes']=[k for k in clip['animators'].get(groups[bone]['uuid'],{}).get('keyframes',[])if k['time']<19/20]+track['keyframes']
        clip['animators'][groups[bone]['uuid']]=track
    root=groups['player_root'];oldpos=channel('player_root','position');roottrack=clip['animators'][root['uuid']]
    roottrack['keyframes']=[k for k in roottrack['keyframes']if k['time']<19/20]
    # Keep the angle unwrapped through a full forward revolution; never rewind.
    angles=[(19,0),(22,-55),(26,-130),(30,-220),(34,-305),(38,-360),(42,-420),(46,-450),(72,-450)]
    if variant=="land":angles=[(19,0),(22,-55),(26,-130),(30,-220),(34,-305),(38,-360),(42,-360),(72,-360)]
    elif variant=="trip":angles=[(19,0),(22,-50),(26,-90),(30,-110),(34,-90),(72,-90)]
    air_end=46 if variant=="crash"else 38 if variant=="land"else 34
    lift=3 if variant=="trip"else 8
    roottrack['keyframes']+=animator(root,[(0,(0,0,0))]+[(t/20,(v,0,0))for t,v in angles])['keyframes']
    def transform(point,bone,t):
        p=list(point)
        while bone:
            g=byid[bone];name=g['name'];rot=channel(name,'rotation');pos=channel(name,'position')if bone!=root['uuid']else []
            rotation=sample(rot,t)if rot else [0,0,0];offset=sample(pos,t)if pos else [0,0,0]
            p=[v+o+d for v,o,d in zip(vector(matrix(*rotation),[v-o for v,o in zip(p,g['origin'])]),g['origin'],offset)]
            bone=parents.get(bone)
        return p
    knee=groups['prfl_right_foreleg'];initial=transform(knee['origin'],knee['uuid'],19/20);base=sample(oldpos,19/20);target=[v+d for v,d in zip(initial,base)]
    roots=[];anchor_z=0
    for frame in range(19*3,72*3+1):
        tick=frame/3;t=tick/20;k=transform(knee['origin'],knee['uuid'],t)
        offset=[target[i]-k[i]for i in range(3)];offset[0]=0
        if tick<=23:anchor_z=offset[2]
        else:offset[2]=anchor_z*max(0,1-(tick-23)/15)
        bottom=min(transform([x,y,z],leaves[e['uuid']],t)[1]for e in model['elements']if e['name']=='skin'for x in [e['from'][0],e['to'][0]]for y in [e['from'][1],e['to'][1]]for z in [e['from'][2],e['to'][2]])
        # Knee remains the support, then momentum lifts a tucked somersault before crashing flat.
        floor=-bottom
        if tick>23:offset[1]=floor+lift*math.sin(math.pi*min(1,(tick-23)/(air_end-23)))if tick<air_end else floor
        else:offset[1]=max(offset[1],floor)
        roots.append((t,offset))
    roottrack['keyframes']+=animator(root,roots,'position')['keyframes'];roottrack['keyframes'].sort(key=lambda k:k['time'])
    model['animations'].append(clip)
