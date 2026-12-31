package com.astravisuals;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;

public final class HudEditorScreen extends Screen {
    private String dragging;
    private int offsetX, offsetY;

    public HudEditorScreen() { super(Text.literal("ASTRA HUD EDITOR")); }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        renderBackground(ctx, mouseX, mouseY, delta);
        ctx.fill(0,0,width,height,0x44000000);
        int accent = 0xFF000000 | (AstraVisualsClient.config.accentColor & 0xFFFFFF);
        ctx.fill(12,12,Math.min(width-12,430),58,0xE8171422);
        ctx.fill(12,12,Math.min(width-12,430),15,accent);
        ctx.drawText(textRenderer,"ASTRA HUD EDITOR",22,25,accent,false);
        ctx.drawText(textRenderer,"Drag enabled HUD elements. Press ESC to save and exit.",22,40,0xFFFFFFFF,false);
        for (String module : AstraVisualsClient.MODULES) {
            if (!AstraVisualsClient.config.enabled.getOrDefault(module,true)) continue;
            int x = AstraVisualsClient.config.x.getOrDefault(module,10);
            int y = AstraVisualsClient.config.y.getOrDefault(module,10);
            int w = module.equals("Armor HUD") ? 116 : module.equals("Effect Timer") ? 154 : Math.max(100,textRenderer.getWidth(module)+18);
            int h = module.equals("Armor HUD") ? 86 : module.equals("Effect Timer") ? 92 : 20;
            ctx.fill(x,y,x+w,y+h,0xAA171323);
            ctx.fill(x,y,x+2,y+h,accent);
            ctx.drawText(textRenderer,module,x+7,y+6,0xFFFFFFFF,false);
            ctx.drawText(textRenderer,"✥",x+w-13,y+5,accent,false);
        }
        super.render(ctx,mouseX,mouseY,delta);
    }

    @Override
    public boolean mouseClicked(Click click, boolean doubled) {
        double mouseX = click.x(), mouseY = click.y();
        if (click.button() == 0) {
            for (int i=AstraVisualsClient.MODULES.length-1;i>=0;i--) {
                String module=AstraVisualsClient.MODULES[i];
                if (!AstraVisualsClient.config.enabled.getOrDefault(module,true)) continue;
                int x=AstraVisualsClient.config.x.getOrDefault(module,10);
                int y=AstraVisualsClient.config.y.getOrDefault(module,10);
                int w=module.equals("Armor HUD")?116:module.equals("Effect Timer")?154:Math.max(100,textRenderer.getWidth(module)+18);
                int h=module.equals("Armor HUD")?86:module.equals("Effect Timer")?92:20;
                if(mouseX>=x&&mouseX<=x+w&&mouseY>=y&&mouseY<=y+h) {
                    dragging=module; offsetX=(int)mouseX-x; offsetY=(int)mouseY-y; return true;
                }
            }
        }
        return super.mouseClicked(click,doubled);
    }

    @Override
    public boolean mouseDragged(Click click,double deltaX,double deltaY) {
        if(dragging!=null) {
            int mouseX = (int)(click.x() + deltaX);
            int mouseY = (int)(click.y() + deltaY);
            AstraVisualsClient.config.x.put(dragging,Math.max(0,Math.min(width-160,mouseX-offsetX)));
            AstraVisualsClient.config.y.put(dragging,Math.max(0,Math.min(height-100,mouseY-offsetY)));
            return true;
        }
        return super.mouseDragged(click,deltaX,deltaY);
    }

    @Override
    public boolean mouseReleased(Click click) {
        if(dragging!=null) { dragging=null; AstraVisualsClient.saveConfig(); return true; }
        return super.mouseReleased(click);
    }

    @Override
    public void close() {
        AstraVisualsClient.saveConfig();
        client.setScreen(new AstraClickGuiScreen());
    }

    @Override
    public boolean shouldPause() { return false; }
}
