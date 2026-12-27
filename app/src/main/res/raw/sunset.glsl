#version 300 es
precision highp float;
in vec2 uv;
uniform float time;
uniform float aspect;
out vec4 color;
float hash(vec2 p) {
    vec3 v=fract(p.xyx*.1031);
    v+=dot(v,v.yzx+33.33);
    return fract((v.x+v.y)*v.z);
}
float cloud(vec2 p) {
    vec2 i=floor(p);
    vec2 f=fract(p);
    f=f*f*(3.-2.*f);
    return mix(mix(hash(i),hash(i+vec2(1,0)),f.x),
        mix(hash(i+vec2(0,1)),hash(i+1.),f.x),f.y);
}
void main(){
    vec2 p=vec2(uv.x,uv.y*aspect);
    float h=uv.y;
    float t=time*.016;
    vec3 sky=mix(vec3(.047,.054,.21),vec3(.10,.36,.78),smoothstep(.0,.32,h));
    sky=mix(sky,vec3(1.,.51,.50),smoothstep(.28,.49,h));
    sky=mix(sky,vec3(1.,.80,.46),smoothstep(.46,.59,h));
    sky=mix(sky,vec3(.15,.16,.50),smoothstep(.55,.89,h));
    vec2 offset=p-vec2(.79,.424*aspect);
    float r=length(offset);
    sky+=vec3(.62,.44,.17)*exp(-r*4.4);
    sky+=vec3(.5,.8,.68)*(1.-smoothstep(.097,.10,r));
    sky+=vec3(.14,.08,.08)*pow(max(0.,sin(atan(offset.y,offset.x)*15.+t)),4.)*exp(-r*3.);
    vec2 cell=floor(p*47.);
    float star=smoothstep(.935,1.,hash(cell));
    sky+=star*(1.-smoothstep(.0,.12,length(fract(p*47.)-.5)))*(.75+.25*sin(time*2.+cell.x))*(1.-smoothstep(.19,.42,h));
    vec2 c=p*vec2(4.,12.)+vec2(t,0.);
    float f=.57*cloud(c)+.26*cloud(c*2.35)+.12*cloud(c*5.7)+.05*cloud(c*11.);
    float cloudiness=smoothstep(.45,.69,f)*smoothstep(.16,.42,h)*(.33+.67*smoothstep(.09,.26,r));
    sky=mix(sky,mix(vec3(1.,.83,.72),vec3(.59,.41,.69),smoothstep(.51,.68,f)),cloudiness*.85);
    float base=.565+.12*sin(uv.x*3.14);
    for(int i=0;i<3;i++) {
        float row=float(i);
        float x=uv.x*8.+row*13.+.22*sin(time*.24)*row;
        float ridge=base+.08*row-.13*cloud(vec2(x,2.2))-.041*cloud(vec2(x*3.8,1.))-.01*cloud(vec2(x*11.,1.));
        sky=mix(sky,mix(vec3(.60,.41,.62),vec3(.105,.14,.36),row*.45),smoothstep(ridge,ridge+.002,h));
    }
    sky+=vec3(.74,.37,.11)*exp(-r*6.);
    sky+=vec3(.15,.16,.29)*exp(-abs(h-.64)*11.)*(.65+.35*f);
    color=vec4(sky,1.);
}
