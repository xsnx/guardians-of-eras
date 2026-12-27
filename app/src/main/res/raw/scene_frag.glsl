#version 300 es
precision highp float;
precision highp sampler2DShadow;
in vec3 N;
in vec3 localPos;
uniform sampler2D pigments;
uniform sampler2D woodland;
uniform sampler2D bastions;
uniform int region;
in vec4 dye;
in vec3 world;
in vec3 lightUV;
flat in int surfaceType;
uniform sampler2DShadow shade;
uniform sampler2D path;
uniform vec3 grass;
uniform vec3 road;
uniform vec2 terrainSize;
uniform vec3 camera;
uniform float time;
uniform float frost;
uniform float hit;
uniform bool night;
uniform int shore;
out vec4 color;

float hash(vec2 p) {
    vec3 p3=fract(vec3(p.xyx)*.1031);
    p3+=dot(p3,p3.yzx+33.33);
    return fract((p3.x+p3.y)*p3.z);
}
float noise(vec2 p) {
    vec2 f=fract(p);
    vec2 i=floor(p);
    f=f*f*(3.-2.*f);
    return mix(mix(hash(i),hash(i+vec2(1.,0.)),f.x),
        mix(hash(i+vec2(0.,1.)),hash(i+1.),f.x),f.y);
}
// Mirror samples within one quarter of the painted material sheet.
// Use gradients before mirroring so all seams pick the same mip level.
vec3 swatch(vec2 u,vec2 cell) {
    vec2 st=abs(fract(u*.5)*2.-1.);
    return textureGrad(pigments,.5*(cell+.018+.964*st), dFdx(u)*.482,dFdy(u)*.482).rgb;
}
float value(vec3 c) { return dot(c,vec3(.27,.61,.12)); }

void main() {
    if (surfaceType<0) {
        color=vec4(.13,.092,.127,1.);
        return;
    }
    if (surfaceType>=2) {
        vec4 paint=surfaceType==2 ? texture(woodland,dye.rg) : texture(bastions,dye.rg);
        if (paint.a<.42) discard;
        // Android texture upload uses premultiplied alpha.
        vec3 ink=paint.rgb/paint.a;
        float tile=floor(dye.b*255.+.5);
        float key=texture(shade,lightUV-vec3(0.,0.,.005));
        vec3 light=mix(vec3(.79,.81,.94),vec3(1.055,1.015,.96),key);
        if (night) light*=vec3(.79,.89,1.10);
        if (surfaceType==2 && tile==10.) light=vec3(1.03,.96,.86);
        if (surfaceType==2 && tile==7.) {
            if (region==7) ink=ink.rbg*vec3(1.3,.52,.33);
            if (region==9) ink=ink.grb*vec3(.78,1.14,1.05);
        }
        if(surfaceType==2 && tile<8.) {
            ink*=dye.a;
            ink=mix(ink,vec3(.10,.19,.23),.09);
        }
        if(surfaceType==3) {
            // Light the weapon on discharge, leaving its masonry and printed lines intact.
            float top=1.-fract(dye.g*3.);
            ink+=hit*smoothstep(.35,.91,top)*(.17+.46*ink);
        }
        color=vec4(ink*light,1.);
        return;
    }
    vec3 n=normalize(N);
    if(dot(n,camera)<0.) n=-n;
    vec3 eye=normalize(camera);
    vec3 albedo=dye.rgb;
    float occlusion=1.;
    vec3 glow=vec3(0.);
    if(surfaceType==1) {
        vec2 uv=world.xz/terrainSize;
        vec2 ground=texture(path,uv).rg;
        float d=ground.r*255.;
        float grain=noise(world.xz*.081);
        float hills=noise(world.xz*.006);
        float detail=noise(world.xz*.026);
        vec2 xy=world.xz;
        vec2 flow=xy+vec2(hills*77.,detail*6.+hills*54.);
        vec3 moss=swatch(flow/437.,vec2(0.,0.));
        vec3 pavers=swatch(mat2(.93,.367,-.367,.93)*xy/321.,vec2(1.,0.));
        float dry=swatch(flow/314.,vec2(1.,1.)).g;
        float brush=value(moss)-.45;
        d+=grain*3.+detail*4.-3.5+brush*13.;
        vec3 lawn=grass*(.67+.40*hills+.13*detail+brush*1.72);
        lawn+=vec3(.1,.06,-.045)*(hills-.42)+vec3(.18,.075,-.13)*brush;
        float green=region==0 || region==1 || region==6 || region==8 || region==10 ? 1. : 0.;
        lawn=mix(lawn,moss*vec3(.96,1.15,1.09),.22*green);
        lawn*=mix(vec3(1.),vec3(.87,.91,1.),green);
        lawn=mix(vec3(.035,.18,.20),lawn,.65+.35*smoothstep(.12,.77,hills+.36*brush));
        if(region==3 || region==4 || region==7) {
            lawn=grass*(.72+.29*hills+.12*detail+.76*(dry-.50)+brush*.47);
        }
        // The middle of a well travelled road is scuffed smooth. More stones
        // show through at the borders and on stretches where the soil is thin.
        float paving=.49+.46*smoothstep(12.,38.,d)+.14*(hills-.5);
        vec3 track=road*(.92+.19*(grain-.5)+.37*(dry-.52)+(value(pavers)-.60)*paving*1.04);
        track+=vec3(.029,.013,.008)*(1.-smoothstep(0.,7.,abs(d-18.)));
        if(region==9) track*=vec3(1.32,1.16,1.03);
        track*=1.-.19*smoothstep(27.,41.,d);
        vec3 bank=mix(grass,vec3(.25,.125,.095),.61)*(.57+.65*dry);
        albedo=mix(mix(track,bank,smoothstep(38.,43.,d)),lawn,smoothstep(43.,54.,d));
        albedo+=vec3(.115,.083,.012)*(1.-smoothstep(0.,6.,abs(d-54.)));
        float edge=min(min(uv.x,1.-uv.x),min(uv.y,1.-uv.y));
        float sunbreak=noise(xy*.0027+vec2(time*.013,0.));
        occlusion=(.68+.32*smoothstep(-.01,.12,edge))*(.85+.22*sunbreak);
        occlusion*=1.-ground.g*.70;
        if(shore!=0 && edge<.11 && d>64.) {
            vec2 b=min(uv,1.-uv)*terrainSize;
            float depth=min(b.x,b.y);
            float bank=70.+(hills-.5)*53.+(detail-.5)*18.-depth;
            float cut=smoothstep(-6.,2.,bank)*smoothstep(65.,94.,d);
            vec2 p=world.xz*vec2(.025,.088);
            float waves=noise(p+vec2(time*.31,time*1.6));
            float spark=smoothstep(.72,.86,waves);
            float crest=sin(bank*.28+time*2.7+detail*2.);
            vec3 liquid;
            if(shore==1) {
                float surf=1.-smoothstep(0.,9.,bank+crest*4.);
                liquid=mix(vec3(.12,.87,.82),vec3(.02,.33,.74),smoothstep(0.,75.,bank));
                liquid+=waves*.15;
                glow=cut*(vec3(.6,.9,1.)*surf+.5*spark+.11*smoothstep(.9,1.,crest));
                albedo=mix(albedo,vec3(.95,.83,.5),smoothstep(-24.,-5.,bank)*smoothstep(75.,96.,d));
            } else if(shore==2) {
                liquid=vec3(.53,.04,.05);
                float hot=smoothstep(.30,.8,detail+.17*waves+.11*crest);
                glow=cut*vec3(.5+.5*hot,.09+hot*.67,.02);
            } else if(shore==3) {
                liquid=vec3(.02,.08,.23);
                glow=cut*vec3(.23,.94,1.)*(spark+.42*(1.-smoothstep(1.,27.,bank))+.1*crest);
            } else {
                float cloud=noise(world.xz*.014+vec2(time*.23,0.))*.6+hills*.4;
                liquid=mix(vec3(.08,.14,.39),vec3(.48,.74,.98),cloud);
                glow=cut*vec3(.22,.62,1.)*(.46*smoothstep(.5,.71,cloud)+spark*.23);
            }
            albedo=mix(albedo,liquid,cut);
        }
    } else {
        occlusion=.81+.19*smoothstep(0.,43.,world.y);
    }
    vec3 dir=normalize(vec3(-.65,1.,-.46));
    float ndl=max(0.,dot(n,dir));
    vec3 q=lightUV;
    q.z-=.002+.004*(1.-ndl);
    vec2 dx=vec2(.00052,0.);
    float sun=(texture(shade,q+dx.xyy)+texture(shade,q-dx.xyy)+
               texture(shade,q+dx.yxy)+texture(shade,q-dx.yxy))*.25;
    vec3 lit;
    if (surfaceType==1) {
        vec3 shadeColor=night ? vec3(.51,.58,.79) : vec3(.61,.67,.82);
        vec3 lightColor=night ? vec3(.87,.98,1.15) : vec3(1.12,1.08,1.01);
        lit=albedo*mix(shadeColor,lightColor,sun)*occlusion+vec3(.032,.025,.048)*(1.-sun);
    } else {
        // Pigment stays in bind space as the model walks, turns and fires.
        vec3 axis=abs(normalize(cross(dFdx(localPos),dFdy(localPos))));
        vec2 proj=axis.y>max(axis.x,axis.z) ? localPos.xz :
            vec2(axis.x>axis.z ? localPos.z : localPos.x,-localPos.y);
        float marks=swatch(proj/110.,vec2(1.,1.)).r;
        vec3 timber=swatch(proj/123.,vec2(0.,1.));
        float mason=swatch(proj/162.,vec2(1.,0.)).r;
        bool wood=distance(albedo,vec3(.631,.318,.161))<.021 ||
                  distance(albedo,vec3(.318,.161,.224))<.021;
        bool stone=distance(albedo,vec3(.686,.659,.678))<.015 ||
                   distance(albedo,vec3(.718,.686,.745))<.015;
        if(wood) albedo=mix(albedo,timber,.59);
        if(stone) albedo*=.43+.83*mason;
        float scratch=marks-.52;
        float diffuse=dot(n,dir)+.64*scratch;
        float wash=.15+.47*smoothstep(-.17,.17,diffuse)+.38*smoothstep(.40,.70,diffuse);
        float key=wash*(.20+.80*sun);
        vec3 shadow=mix(vec3(.37,.31,.43),vec3(.59,.62,.77),.5+.5*n.y);
        vec3 gold=night ? vec3(.29,.57,.65) : vec3(.79,.61,.35);
        if(night) shadow*=vec3(.83,.88,1.);
        vec3 pigment=mix(vec3(value(albedo)),albedo,.82);
        lit=pigment*(shadow+key*gold)*occlusion;
        lit+=pigment*max(dot(n,normalize(vec3(-.72,.24,.71))),0.)*vec3(.24,.22,.21);
        // A broken bright stroke on sunward edges, ink on the opposite silhouette.
        float facing=abs(dot(n,eye));
        float outline=1.-smoothstep(.067,.30,facing+scratch*.24);
        float hatch=1.-smoothstep(.0,.13,abs(fract((proj.x-proj.y*.69)*.238+marks*.56)-.5));
        float focus=1.-smoothstep(.24,.65,fwidth(proj.x)+fwidth(proj.y));
        lit*=1.+scratch*.90-hatch*focus*.26*(1.-key);
        lit+=vec3(1.,.79,.44)*smoothstep(.66,.93,key)*(1.-smoothstep(.15,.55,facing))*.45;
        lit=mix(lit,vec3(.074,.055,.094),outline*.76);
        lit=mix(lit,albedo*(1.12+scratch*.39)+vec3(.16,.11,.07),dye.a);
        // Keep the shaded folds and silhouettes visible under damage and ice.
        // A soft shoulder preserves the hue of bright armour in direct sun.
        vec3 excess=max(lit-.71,vec3(0.));
        lit-=excess-excess/(1.+excess*2.7);
        float sheen=.33+.76*value(lit)+.27*(1.-facing);
        lit=mix(lit,vec3(.30,.81,1.)*sheen,frost*.85);
        lit+=hit*vec3(.51,.28,.14)*sheen;
    }
    color=vec4(lit+glow,1.);
}
