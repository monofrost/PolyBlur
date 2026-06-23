package org.polyfrost.polyblur.blurs.phosphor;

import cc.polyfrost.oneconfig.events.event.RenderEvent;
import cc.polyfrost.oneconfig.events.event.Stage;
import cc.polyfrost.oneconfig.libs.eventbus.Subscribe;
import cc.polyfrost.oneconfig.libs.universal.UMinecraft;
import cc.polyfrost.oneconfig.libs.universal.UResolution;
import org.polyfrost.polyblur.PolyBlur;
import org.polyfrost.polyblur.mixin.ShaderGroupAccessor;
import net.minecraft.client.Minecraft;
import net.minecraft.client.shader.Shader;
import net.minecraft.client.shader.ShaderGroup;
import net.minecraft.client.shader.ShaderUniform;
import net.minecraft.util.ResourceLocation;

import java.io.IOException;
import java.util.List;

public class PhosphorBlur {
    private static boolean lastEnabled = false;

    private static final ResourceLocation phosphorBlur =
            new ResourceLocation("shaders/post/phosphor_motion_blur.json");

    @Subscribe
    private void onRenderTick(RenderEvent event) {
        if (event.stage != Stage.END) {
            return;
        }

        if (!isShaderActive() || lastEnabled != PolyBlur.instance.config.enabled) {
            lastEnabled = PolyBlur.instance.config.enabled;

            if (PolyBlur.instance.config.blurMode == 1) {
                reloadBlur();
            }
        }
    }

    public static void reloadBlur() {
        if (UMinecraft.getWorld() == null) {
            return;
        }

        boolean shouldEnable =
                PolyBlur.instance.config.enabled &&
                        PolyBlur.instance.config.blurMode == 1;

        if (!isShaderActive() && shouldEnable) {
            try {
                ShaderGroup shader = new ShaderGroup(
                        Minecraft.getMinecraft().getTextureManager(),
                        Minecraft.getMinecraft().getResourceManager(),
                        Minecraft.getMinecraft().getFramebuffer(),
                        phosphorBlur
                );

                shader.createBindFramebuffers(
                        UResolution.getWindowWidth(),
                        UResolution.getWindowHeight()
                );

                ((EntityRendererHook) Minecraft.getMinecraft().entityRenderer)
                        .setPhosphorShader(shader);

                reloadIntensity();
            } catch (IOException e) {
                e.printStackTrace();
            }

        } else if (isShaderActive() && !shouldEnable) {
            EntityRendererHook hook =
                    (EntityRendererHook) UMinecraft.getMinecraft().entityRenderer;

            if (hook.getPhosphorShader() != null) {
                hook.getPhosphorShader().deleteShaderGroup();
            }

            hook.setPhosphorShader(null);
        }
    }

    public static void reloadIntensity() {
        try {
            ShaderGroup shaderGroup =
                    ((EntityRendererHook) UMinecraft.getMinecraft().entityRenderer)
                            .getPhosphorShader();

            if (shaderGroup == null) {
                return;
            }

            List<Shader> shaders =
                    ((ShaderGroupAccessor) shaderGroup).getListShaders();

            if (shaders == null) {
                return;
            }

            float originalStrength = PolyBlur.instance.config.strength;
            float phosphorMode = PolyBlur.instance.config.phosphorMode;
            float strength = originalStrength / 10.0f;

            if (phosphorMode == 0) {
                strength = 0.7f + (originalStrength / 100.0f) * 3.0f - 0.01f;
            } else if (phosphorMode == 1) {
                if (strength >= 1.0f) strength = 0.99f;
                strength = 1.0f - strength;
            }

            for (Shader shader : shaders) {
                ShaderUniform uniform = shader.getShaderManager().getShaderUniform("Config");

                if (uniform == null) {
                    continue;
                }

                uniform.set(strength, phosphorMode);
            }

        } catch (Exception ex) {
            ex.printStackTrace();
        }
    }

    private static boolean isShaderActive() {
        return ((EntityRendererHook) UMinecraft.getMinecraft().entityRenderer)
                .getPhosphorShader() != null
                //#if MC<=11202
                && net.minecraft.client.renderer.OpenGlHelper.shadersSupported
                //#endif
                ;
    }
}
