package com.zerotheabsolute.usefuloverlays;

import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.block.BlockState;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.render.*;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.LightType;
import net.minecraft.world.World;
import org.joml.Matrix4f;

public class LightLevelRenderer {
    private final MinecraftClient client = MinecraftClient.getInstance();
    
    public void render(WorldRenderContext context) {
        if (client.world == null || client.player == null) return;
        
        World world = client.world;
        BlockPos playerPos = client.player.getBlockPos();
        Vec3d cameraPos = context.camera().getPos();
        MatrixStack matrices = context.matrixStack();
        
        matrices.push();
        matrices.translate(-cameraPos.x, -cameraPos.y, -cameraPos.z);
        
        // Get the vertex consumers from context
        VertexConsumerProvider consumers = context.consumers();
        if (consumers == null) {
            UsefulOverlaysMod.LOGGER.warn("No vertex consumers available");
            matrices.pop();
            return;
        }
        
        // Render state is handled by the render layer
        
        TextRenderer textRenderer = client.textRenderer;
        
        int radius = 24; // Increased render distance
        int count = 0;
        
        for (int x = -radius; x <= radius; x++) {
            for (int z = -radius; z <= radius; z++) {
                for (int y = -radius; y <= radius; y++) { // Match vertical distance to horizontal
                    BlockPos checkPos = playerPos.add(x, y, z);
                    BlockState state = world.getBlockState(checkPos);
                    
                    // Check if this is a solid block with air above
                    if (state.isOpaqueFullCube() && world.getBlockState(checkPos.up()).isAir()) {
                        BlockPos lightPos = checkPos.up();
                        
                        int blockLight = world.getLightLevel(LightType.BLOCK, lightPos);
                        int skyLight = world.getLightLevel(LightType.SKY, lightPos);
                        int combinedLight = Math.max(blockLight, skyLight);
                        
                        // Show all light levels from 0-15
                        renderLightLevel(matrices, consumers, checkPos, combinedLight, context);
                        count++;
                    }
                }
            }
        }
        
        // Render state cleanup handled by render layer
        
        matrices.pop();
    }
    
    private void renderLightLevel(MatrixStack matrices, VertexConsumerProvider consumers,
                                  BlockPos pos, int lightLevel, WorldRenderContext context) {
        float x = pos.getX();
        float y = pos.getY() + 1.01f; // Higher offset to prevent z-fighting
        float z = pos.getZ();
        
        // Color based on light level
        int color;
        if (lightLevel == 0) {
            color = 0xFF0000; // Red - hostile mobs spawn
        } else if (lightLevel <= 7) {
            color = 0xFFFF00; // Yellow - mobs can spawn in darkness
        } else {
            color = 0x00FF00; // Green - safe
        }
        
        float r = ((color >> 16) & 0xFF) / 255f;
        float g = ((color >> 8) & 0xFF) / 255f;
        float b = (color & 0xFF) / 255f;
        float alpha = 0.8f; // Increased opacity for better visibility
        
        Matrix4f matrix = matrices.peek().getPositionMatrix();
        
        // Draw thicker outline around the block top
        VertexConsumer lineConsumer = consumers.getBuffer(RenderLayer.getDebugLineStrip(6.0)); // Doubled thickness
        
        // Draw a square outline with slight inset to avoid edge conflicts
        float inset = 0.01f;
        lineConsumer.vertex(matrix, x + inset, y, z + inset).color(r, g, b, alpha);
        lineConsumer.vertex(matrix, x + 1 - inset, y, z + inset).color(r, g, b, alpha);
        lineConsumer.vertex(matrix, x + 1 - inset, y, z + 1 - inset).color(r, g, b, alpha);
        lineConsumer.vertex(matrix, x + inset, y, z + 1 - inset).color(r, g, b, alpha);
        lineConsumer.vertex(matrix, x + inset, y, z + inset).color(r, g, b, alpha);
        
        // Draw text in center of block
        matrices.push();
        matrices.translate(x + 0.5, y + 0.1, z + 0.5); // Higher text position
        
        // Render text flat on top of block (no camera rotation)
        // Just rotate to face upward
        matrices.multiply(net.minecraft.util.math.RotationAxis.POSITIVE_X.rotationDegrees(90));
        
        matrices.scale(-0.04f, -0.04f, 0.04f); // Slightly larger text
        
        String text = String.valueOf(lightLevel);
        float textWidth = client.textRenderer.getWidth(text);
        
        // Draw text with matching color
        int textColor = color | 0xFF000000; // Add full alpha to the color
        net.minecraft.text.OrderedText orderedText = net.minecraft.text.OrderedText.styledForwardsVisitedString(text, net.minecraft.text.Style.EMPTY);
        client.textRenderer.drawWithOutline(
            orderedText, 
            -textWidth / 2.0f, 
            0, 
            textColor, 
            0x000000, // Black outline for contrast
            matrices.peek().getPositionMatrix(), 
            consumers, 
            15728880
        );
        
        matrices.pop();
    }
}