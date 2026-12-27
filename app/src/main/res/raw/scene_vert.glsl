#version 300 es
precision highp float;
layout(location=0) in vec3 position;
layout(location=1) in vec3 normal;
layout(location=2) in vec4 pigment;
layout(location=3) in float joint;
uniform vec4 model; // translation, scale
uniform vec4 pose;  // sin yaw, cos yaw, stride phase, recoil
uniform vec4 lens;  // world width, world height, horizontal and vertical origin
uniform vec4 view;  // projected ground, rise, sin and cos of camera yaw
uniform vec2 inkStep;
uniform vec3 sun;   // shadow origin and extent
uniform float clockTime;
uniform bool casting;
out vec3 N;
out vec3 localPos;
out vec4 dye;
out vec3 world;
out vec3 lightUV;
flat out int surfaceType;

vec2 spin(vec2 p, vec2 sc) {
    return vec2(sc.y*p.x+sc.x*p.y,sc.y*p.y-sc.x*p.x);
}
void main() {
    vec3 p=position;
    localPos=position;
    vec3 n=normal;
    float j=abs(joint);
    float t=clockTime;
    if(j>=1. && j<=3.) {
        float a=sin(pose.z)*.62;
        if(j==2. || joint==3.) a=-a;
        float hip=j==3. ? 54. : 31.;
        vec2 rot=vec2(sin(a),cos(a));
        p.y-=hip;
        p.yz=spin(p.yz,rot);
        n.yz=spin(n.yz,rot);
        p.y+=hip;
    } else if(j==4.) {
        p.x+=sin(pose.z)*max(0.,-p.z-30.)*.28;
    } else if(j==5.) {
        p.z+=sin(t*4.6+p.x*.15)*4.;
        p.y+=sin(t*3.1+p.x*.1)*2.;
    } else if(j==6. || j==7.) {
        vec2 rot=vec2(sin(t*1.65),cos(t*1.65));
        p.xz=spin(p.xz,rot);
        n.xz=spin(n.xz,rot);
        p.y+=sin(t*3.)*5.;
    } else if(j==8.) {
        p.y+=sin(t*4.)*6.;
    } else if(j==9.) {
        float sway=sin(t*1.65+p.z*.013+p.x*.004);
        p.x+=sway*pow(max(p.y,0.)*.01,2.)*3.1;
    } else if(j==11. || j==16.) {
        float a=-1.52*pose.w;
        vec2 rot=vec2(sin(a),cos(a));
        if(j==16.) p=mix(p,vec3(0.,185.,-35.),smoothstep(.06,.32,pose.w));
        p.y-=146.;
        p.yz=spin(p.yz,rot);
        n.yz=spin(n.yz,rot);
        p.y+=146.;
    } else if(j==12.) {
        vec2 rot=vec2(sin(pose.z),cos(pose.z));
        p.yz=spin(p.yz,rot);
        n.yz=spin(n.yz,rot);
    } else if(j==13.) {
        p.z+=14.*pose.w*smoothstep(-8.,8.,p.x)*smoothstep(3.,17.,p.z);
    } else if(j==14.) {
        p=mix(p,vec3(0.,143.,34.),smoothstep(.04,.25,pose.w));
    } else if(j==15.) {
        p.z+=68.*pose.w*(1.-smoothstep(0.,71.,abs(p.x)));
    }
    p.z-=pose.w*10.;
    p.xz=spin(p.xz,pose.xy);
    n.xz=spin(n.xz,pose.xy);
    if(model.w>0. && abs(model.x)+abs(model.z)>0.) p.z*=.78;
    world=model.xyz+p*model.w;
    N=n;
    dye=pigment;
    surfaceType=j==10. ? 1 : j==17. ? 2 : j==18. ? 3 : 0;
    if (surfaceType>=2) {
        float tile=floor(pigment.b*255.+.5);
        // Keep the sampling footprint inside each illustration, including at a distance.
        vec2 inset=vec2(.014,.019);
        vec2 st=mix(inset,1.-inset,pigment.rg);
        dye.rg=(vec2(mod(tile,4.),floor(tile*.25))+st)/vec2(4.,3.);
    }
    vec2 l=(world.xz+world.y*vec2(.65,.46)-sun.xy)/sun.z;
    // Place the caster at the middle of the footprint rather than the near lip.
    if(surfaceType==3) l-=vec2(0.,25.*model.w/sun.z);
    if(surfaceType==2 && dye.b*255.<9.5) l-=vec2(0.,16./sun.z);
    lightUV=vec3(l,.68-world.y*.0014);
    if(casting) {
        gl_Position=vec4(lightUV*2.-1.,1.);
    } else {
        vec2 xz=spin(world.xz,view.zw);
        vec2 screen=(vec2(xz.x,xz.y*view.x-world.y*view.y)+lens.zw)/lens.xy;
        // Keep a standing illustration at its foot's depth across the whole silhouette.
        float depth = xz.y*view.y + world.y * (surfaceType>=2 ? .18 : view.x);
        gl_Position=vec4(screen.x*2.-1.,1.-screen.y*2.,-depth*.00022,1.);
        if (gl_InstanceID==1) {
            // The ink shell shares the original skinning, including limbs and recoil.
            vec2 facing=spin(n.xz,view.zw);
            vec2 dir=vec2(facing.x,n.y*view.y-facing.y*view.x);
            gl_Position.xy+=dir*inkStep;
            gl_Position.z+=.0032;
            surfaceType=-1;
        }
    }
}
