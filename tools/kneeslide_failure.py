"""A knee catch followed by a forward spill; times here are real server ticks."""
import copy,math
from hollow_kinematics import matrix,vector
from generate_rasengan import animator,player_animator,ident

def add_failure(model,sample):
    groups={g['name']:g for g in model['groups']};byid={g['uuid']:g for g in model['groups']};parents={};leaves={}
    def walk(nodes,parent=None):
        for node in nodes:
            if isinstance(node,dict):parents[node['uuid']]=parent;walk(node['children'],node['uuid'])
            else:leaves[node]=parent
    walk(model['outliner'])
    clip=copy.deepcopy(next(a for a in model['animations'] if a['name']=='kneeslide'))
    clip['name']='kneeslide_fail';clip['uuid']=ident('animation/kneeslide_fail');clip['length']=72/20
    def channel(bone,ch):
        return [(k['time'],tuple(float(k['data_points'][0][c])for c in 'xyz'))for k in clip['animators'].get(groups[bone]['uuid'],{}).get('keyframes',[])if k['channel']==ch]
    # Keep the successful run and first ten ticks of sliding byte-for-byte.
    poses={
      'pra_right_arm':[(27,(-105,0,18)),(31,(-125,0,16)),(36,(-125,0,22)),(40,(-150,0,22)),(44,(-150,0,22)),(50,(-65,0,18)),(58,(-35,0,12)),(64,(8,0,6)),(72,(0,0,0))],
      'pla_left_arm':[(27,(-105,0,-18)),(31,(-125,0,-16)),(36,(-125,0,-22)),(40,(-150,0,-22)),(44,(-150,0,-22)),(50,(-65,0,-18)),(58,(-35,0,-12)),(64,(8,0,-6)),(72,(0,0,0))],
      'prfa_right_forearm':[(28,(-10,0,0)),(34,(-15,0,0)),(38,(-75,0,0)),(44,(-75,0,0)),(52,(-65,0,0)),(64,(-15,0,0)),(72,(0,0,0))],
      'plfa_left_forearm':[(28,(-10,0,0)),(34,(-15,0,0)),(38,(-75,0,0)),(44,(-75,0,0)),(52,(-65,0,0)),(64,(-15,0,0)),(72,(0,0,0))],
      'pw_waist':[(28,(8,0,0)),(34,(0,0,0)),(44,(0,0,0)),(52,(12,0,0)),(64,(5,0,0)),(72,(0,0,0))],
      'h_ph_head':[(28,(-8,0,0)),(34,(-15,0,0)),(44,(-15,0,0)),(58,(-8,0,0)),(72,(0,0,0))],
      'prl_right_leg':[(28,(-12,0,6)),(32,(-10,0,7)),(38,(0,0,6)),(44,(0,0,6)),(50,(-45,0,8)),(56,(-35,0,8)),(64,(-15,0,6)),(72,(0,0,0))],
      'pll_left_leg':[(28,(-12,0,-6)),(32,(-8,0,-7)),(38,(0,0,-6)),(44,(0,0,-6)),(50,(-40,0,-8)),(56,(-40,0,-8)),(64,(-12,0,-6)),(72,(0,0,0))],
    }
    for bone in ['prfl_right_foreleg','plfl_left_foreleg']:
        poses[bone]=[(28,(80,0,0)),(32,(35,0,0)),(38,(12,0,0)),(44,(12,0,0)),(50,(90,0,0)),(56,(105,0,0)),(64,(35,0,0)),(72,(0,0,0))]
    for bone,keys in poses.items():
        old=channel(bone,'rotation');start=sample(old,24/20)if old else [0,0,0]
        # Pose tables use forward-negative X; player_animator converts to rig coordinates.
        keys=[(24/20,(-start[0],start[1],start[2]))]+[(t/20,v)for t,v in keys]
        track=player_animator(groups[bone],keys)
        track['keyframes']=[k for k in clip['animators'].get(groups[bone]['uuid'],{}).get('keyframes',[])if k['time']<24/20]+track['keyframes']
        clip['animators'][groups[bone]['uuid']]=track
    root=groups['player_root'];oldpos=channel('player_root','position');roottrack=clip['animators'][root['uuid']]
    roottrack['keyframes']=[k for k in roottrack['keyframes']if k['time']<24/20]
    angles=[(24,0),(27,-50),(31,-90),(34,-120),(38,-90),(44,-90),(50,-55),(58,-15),(64,0),(72,0)]
    roottrack['keyframes']+=animator(root,[(0,(0,0,0))]+[(t/20,(v,0,0))for t,v in angles])['keyframes']
    def transform(point,bone,t):
        p=list(point)
        while bone:
            g=byid[bone];name=g['name'];rot=channel(name,'rotation');pos=channel(name,'position')if bone!=root['uuid']else []
            rotation=sample(rot,t)if rot else [0,0,0];offset=sample(pos,t)if pos else [0,0,0]
            p=[v+o+d for v,o,d in zip(vector(matrix(*rotation),[v-o for v,o in zip(p,g['origin'])]),g['origin'],offset)]
            bone=parents.get(bone)
        return p
    knee=groups['prfl_right_foreleg'];initial=transform(knee['origin'],knee['uuid'],24/20);base=sample(oldpos,24/20);target=[v+d for v,d in zip(initial,base)]
    roots=[];anchor_z=0
    for frame in range(24*3,72*3+1):
        tick=frame/3;t=tick/20;k=transform(knee['origin'],knee['uuid'],t)
        offset=[target[i]-k[i]for i in range(3)];offset[0]=0
        if tick<=28:anchor_z=offset[2]
        else:offset[2]=anchor_z*max(0,1-(tick-28)/16)
        bottom=min(transform([x,y,z],leaves[e['uuid']],t)[1]for e in model['elements']if e['name']=='skin'for x in [e['from'][0],e['to'][0]]for y in [e['from'][1],e['to'][1]]for z in [e['from'][2],e['to'][2]])
        # Knee remains the support, then momentum lifts the body before the hands land.
        floor=-bottom
        if tick>28:offset[1]=floor+4*math.sin(math.pi*min(1,(tick-28)/10))if tick<38 else floor
        else:offset[1]=max(offset[1],floor)
        roots.append((t,offset))
    roottrack['keyframes']+=animator(root,roots,'position')['keyframes'];roottrack['keyframes'].sort(key=lambda k:k['time'])
    model['animations'].append(clip)
