#version 120

uniform sampler2D DiffuseSampler;
uniform sampler2D PrevSampler;

varying vec2 texCoord;

uniform vec2 Config = vec2(0.7, 0.0);

void main() {
    vec4 CurrTexel = texture2D(DiffuseSampler, texCoord);
    vec4 PrevTexel = texture2D(PrevSampler, texCoord);
    float strength = Config.x;

    if (Config.y == 0) {
        gl_FragColor = vec4(max(PrevTexel.rgb * vec3(strength), CurrTexel.rgb), 1.0);
    } else if (Config.y == 1) {
        gl_FragColor = vec4(mix(PrevTexel.rgb, CurrTexel.rgb, strength), 1.0);
    } else {
        PrevTexel.a = max(0.0, min(PrevTexel.a - 0.325, PrevTexel.a * strength * 0.95));

        vec3 blendedRGB = PrevTexel.rgb * PrevTexel.a + CurrTexel.rgb * (1.0 - PrevTexel.a);
        gl_FragColor = vec4(blendedRGB, 1.0);
    }
}
