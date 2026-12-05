"""Authored rig preview; not a recording of Minecraft rendering or player controls."""
import sys,json,math
from pathlib import Path
import numpy as np
from PIL import Image,ImageDraw
sys.path.insert(0,str(Path(__file__).resolve().parent))
from preview_getsuga import rig,CORNERS,FACES
ROOT=Path(__file__).resolve().parents[1]
def frame(model,name,tick,width=310):
    clip=next(a for a in model['animations'] if a['name']==name);m=dict(model);m['animations']=[clip]
    t=min(tick/20,clip['length']);leaves,groups,tf=rig(m,t)
    w,h=width,400;im=Image.new('RGB',(w,h),(220,228,235));d=ImageDraw.Draw(im);scale=8
    right=np.array([.35,0,-.94]);depth=np.array([.94,.05,.35]);up=np.cross(depth,right);up/=np.linalg.norm(up)
    # Approximate ordinary jump physics, solely to show the authored airborne pose.
    elapsed=max(0,tick-16);height=max(0,(.36 if name=='kane' else .48)*elapsed-.04*elapsed*elapsed)*16 if name in {'kane','ronaldo'} and tick>=16 else 0
    def project(p):return(w/2+p@right*scale,365-(p@up+height)*scale)
    d.line((0,365,w,365),fill=(115,125,130));d.text((10,10),f'{name}  t={tick/20:.2f}s',fill=(25,35,45));d.text((10,27),'Rig preview / camera follows player',fill=(25,35,45))
    faces=[]
    for e in m['elements']:
        if e['name']!='skin':continue
        parent=leaves[e['uuid']];bone=groups[parent]['name'];color=(175,155,125)
        if 'right_leg' in bone or 'right_foreleg' in bone:color=(195,75,65)
        elif 'left_leg' in bone or 'left_foreleg' in bone:color=(70,110,175)
        lo=np.array(e['from']);hi=np.array(e['to']);ps=tf((lo+hi)/2+CORNERS*(hi-lo)/2,parent)
        for j,f in enumerate(FACES):faces.append((np.mean(ps[f]@depth),[project(p)for p in ps[f]],tuple(int(c*(.76+j*.035))for c in color)))
    for _,q,c in sorted(faces,key=lambda x:x[0],reverse=True):d.polygon(q,fill=c,outline=(70,75,80))
    return im
if __name__=='__main__':
    m=json.loads((ROOT/'src/main/resources/bettermodel/players/motionrp_performances.bbmodel').read_text());frames=[]
    if '--variants' in sys.argv:
        for tick in range(73):
            canvas=Image.new('RGB',(1260,400))
            for i,name in enumerate(['kneeslide_fail','kneeslide_fail_land','kneeslide_fail_trip']):canvas.paste(frame(m,name,tick,width=420),(420*i,0))
            frames.append(canvas)
        path=ROOT/'docs/previews/kneeslide-variants-v0997.gif'
    elif '--failure' in sys.argv:
        frames=[frame(m,'kneeslide_fail',tick,width=620)for tick in range(73)]
        path=ROOT/'docs/previews/kneeslide-fail-v0996.gif'
    else:
        for tick in range(76):
            canvas=Image.new('RGB',(620,400));canvas.paste(frame(m,'kane',tick),(0,0));canvas.paste(frame(m,'ronaldo',tick),(310,0));frames.append(canvas)
        path=ROOT/'docs/previews/goal-performances-v0993.gif'
    path.parent.mkdir(parents=True,exist_ok=True)
    frames[0].save(path,save_all=True,append_images=frames[1:]+[frames[-1]]*12,duration=50,loop=0,optimize=True);print(path)
