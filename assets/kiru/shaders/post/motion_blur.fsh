#version 330
#ifdef VECTOR_EXPLICIT_IO
#extension GL_ARB_separate_shader_objects : require
layout(location = 0) in vec2 texCoord;
layout(location = 0) out vec4 fragColor;
#else
in vec2 texCoord;
out vec4 fragColor;
#endif

uniform sampler2D Scene;
uniform sampler2D Depth;

layout(std140) uniform VectorMotion {
    mat4 previousClip;
    vec4 viewport;  // resolution, exposure in frames, maximum radius in pixels
    vec4 depthInfo; // depth to clip scale and offset, infinite depth, maximum pairs
};

void main() {
    vec4 center = texture(Scene, texCoord);
    float depth = texture(Depth, texCoord).r;
    vec4 before = previousClip * vec4(texCoord * 2.0 - 1.0, depth * depthInfo.x + depthInfo.y, 1.0);
    if (before.w <= 0.00001) {
        fragColor = center;
        return;
    }
    vec2 motion = (texCoord - (before.xy / before.w * 0.5 + 0.5)) * viewport.xy;
    float speed = length(motion);
    float radius = min(viewport.w, speed * 0.5 * viewport.z);
    if (radius < 0.35) {
        fragColor = center;
        return;
    }

    // Gather symmetrically in the current image. No old pixels are fed back into a new frame.
    float reach = min(depthInfo.w, radius);
    int pairs = int(ceil(reach));
    vec2 stepUV = motion * (radius / (speed * reach)) / viewport.xy;
    float tolerance = max(0.00004, abs(depth - depthInfo.z) * 0.25);
    vec3 sum = center.rgb;
    float total = 1.0;
    for (int i = 1; i <= pairs; ++i) {
        vec2 delta = stepUV * float(i);
        // Fade in the outer pair as the shutter opens. The taps already in view
        // keep their positions instead of jumping when the pair count changes.
        float coverage = clamp(reach + 1.0 - float(i), 0.0, 1.0);
        float weight = coverage * (1.0 - 0.7 * min(1.0, float(i) / reach));
        vec2 nearUV = texCoord - delta;
        vec2 farUV = texCoord + delta;
        // Colour and depth must use the same nearest texel along silhouettes.
        float a = weight * max(0.0, 1.0 - abs(texture(Depth, nearUV).r - depth) / tolerance);
        float b = weight * max(0.0, 1.0 - abs(texture(Depth, farUV).r - depth) / tolerance);
        sum += texture(Scene, nearUV).rgb * a + texture(Scene, farUV).rgb * b;
        total += a + b;
    }
    fragColor = vec4(sum / total, center.a);
}
