package carbonconfiglib.gui.base.states;

import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.renderpearl.api.pipeline.PrimitiveTopology;

import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.renderer.BindGroupLayouts;
import net.minecraft.client.renderer.pipeline.RenderPipelines;
import net.minecraft.client.renderer.pipeline.variant.GuiRenderPipelineVariant;
import net.minecraft.resources.Identifier;

public class CarbonRenderPipelines {
//    public static final RenderPipeline GUI = RenderPipeline.builder(RenderPipeline.GUI_SNIPPET).withLocation(Identifier.fromNamespaceAndPath("carbonconfig", "pipeline/_gui")).withVertexBinding(0, DefaultVertexFormat.POSITION_COLOR).withPrimitiveTopology(PrimitiveTopology.TRIANGLES).build();
	public static final GuiPipeline GUI = GuiPipeline.of(() -> RenderPipeline.builder(RenderPipelines.GLOBALS_SNIPPET)
			.withLocation(Identifier.fromNamespaceAndPath("carbonconfig", "pipeline/gui"))
			.withBindGroupLayout(BindGroupLayouts.PROJECTION)
			.withBindGroupLayout(BindGroupLayouts.DYNAMIC_TRANSFORMS)
			.withColorTargetState(GuiRenderPipelineVariant.DEFAULT.colorTargetState())
			.withPrimitiveTopology(PrimitiveTopology.TRIANGLES)
			.withVertexShader("core/gui")
			.withFragmentShader("core/gui")
			.withVertexBinding(0, DefaultVertexFormat.POSITION_COLOR)
			.build());
}
