#version 300 es
precision highp float;
in vec4 dye;
flat in int surfaceType;
uniform sampler2D woodland;
uniform sampler2D bastions;
void main(){
    if (surfaceType>=2) {
        float ink=surfaceType==2 ? texture(woodland,dye.rg).a : texture(bastions,dye.rg).a;
        if (ink<.5) discard;
    }
}
