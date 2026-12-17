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
layout(std140) uniform VectorMotion {
    vec4 persistence;
};

void main() {
    // The blend unit mixes the preceding world image into the live target and preserves its alpha.
    fragColor = vec4(texture(Scene, texCoord).rgb, persistence.x);
}
