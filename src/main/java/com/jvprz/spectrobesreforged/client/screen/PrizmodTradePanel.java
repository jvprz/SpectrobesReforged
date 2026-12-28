package com.jvprz.spectrobesreforged.client.screen;
import com.jvprz.spectrobesreforged.client.feature.prizmod.*;
import com.jvprz.spectrobesreforged.client.ui.DeviceUi;
import com.jvprz.spectrobesreforged.common.network.*;
import java.util.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.network.PacketDistributor;
/** Modal inside the existing Prizmod menu, so opening it never closes the server container. */
public final class PrizmodTradePanel {
    private final Runnable close;
    private final List<Button> buttons=new ArrayList<>();
    private boolean choosing;
    private int page, x,y,w,h,oldWidth,oldHeight;
    private long seen=-1;
    public PrizmodTradePanel(Runnable close) {this.close=close;send(C2SPrizmodTrade.LIST,null,null);}
    private static Component text(String key,Object...args) {return Component.translatable("gui.spectrobesreforged.trade."+key,args);}
    private static Component species(String key) {return Component.translatableWithFallback("spectrobesreforged.spectrobe."+key,key);}
    private void send(int action,UUID target,UUID offer) {
        var s=ClientTradeState.state;
        PacketDistributor.sendToServer(new C2SPrizmodTrade(action,target==null?C2SPrizmodTrade.NONE:target,
                s==null?C2SPrizmodTrade.NONE:s.session(),s==null?0:s.revision(),offer==null?C2SPrizmodTrade.NONE:offer));
    }
    private void showOffers() {
        choosing=false;seen=-1;
    }
    public void back() {
        var state=ClientTradeState.state;
        if(choosing &&state!=null &&state.phase()==3)showOffers();
        else close();
    }
    public void close() {
        var s=ClientTradeState.state;
        if(s!=null &&s.phase()>=1 &&s.phase()<=3)send(C2SPrizmodTrade.CANCEL,null,null);
        choosing=false;close.run();
    }
    private void button(String key,int bx,int by,int bw,Runnable action) {
        buttons.add(DeviceUi.button(Minecraft.getInstance().font,text(key),bx,by,bw,18,b->action.run()));
    }
    private void rebuild(int width,int height) {
        var mc=Minecraft.getInstance();var s=ClientTradeState.state;
        oldWidth=width;oldHeight=height;seen=ClientTradeState.revision;
        w=Math.min(420,width-16);h=Math.min(260,height-16);x=(width-w)/2;y=(height-h)/2;
        if(s!=null &&s.phase()!=3)choosing=false;
        buttons.clear();
        if(s!=null &&s.phase()==3 &&choosing) {
            button("offers",x+8,y+h-26,138,this::showOffers);
            button("cancel",x+w-146,y+h-26,138,this::close);
        } else if(s!=null &&s.phase()>=1 &&s.phase()<=3) {
            button("cancel",x+8,y+h-26,138,this::close);
        } else button("back",x+8,y+h-26,90,this::close);
        if(s==null)return;
        if(s.phase()==0) {
            int start=page*6;page=Math.min(page,Math.max(0,(s.nearby().size()-1)/6));start=page*6;
            for(int i=start;i<Math.min(start+6,s.nearby().size());i++) {
                var peer=s.nearby().get(i);
                buttons.add(DeviceUi.button(mc.font,Component.literal(peer.name()),x+20,y+65+(i-start)*21,w-40,18,
                    b->send(C2SPrizmodTrade.INVITE,peer.id(),null)));
            }
            button("refresh",x+w-98,y+h-26,90,()->send(C2SPrizmodTrade.LIST,null,null));
            if(s.nearby().size()>6)button("next",x+w/2-40,y+h-26,80,()-> {page=(page+1)%((s.nearby().size()+5)/6);seen=-1;});
        } else if(s.phase()==2)button("accept",x+w-128,y+h-26,120,()->send(C2SPrizmodTrade.ACCEPT,null,null));
        else if(s.phase()==3 &&choosing) {
            var box=ClientPrizmodState.BOX;
            int rows=Math.max(1,Math.min(6,(h-110)/22));
            page=Math.min(page,Math.max(0,(box.size()-1)/rows));int start=page*rows;
            for(int i=start;i<Math.min(start+rows,box.size());i++) {
                var entry=box.get(i);
                boolean favorite=ClientPrizmodState.layout.favorites().contains(entry.id());
                var label=Component.literal(mc.font.plainSubstrByWidth((favorite?"★ ":"")+species(entry.species()).getString()+" · "+text("level",entry.level(),entry.color()).getString(),w-60));
                var offerButton=DeviceUi.button(mc.font,label,x+20,y+53+(i-start)*22,w-40,18,b-> {
                    send(C2SPrizmodTrade.OFFER,null,entry.id());showOffers();
                });
                offerButton.setTooltip(net.minecraft.client.gui.components.Tooltip.create(Component.literal(
                    text("stats",entry.hpCur(),entry.hp(),entry.atk(),entry.def()).getString()+"\n"+
                    text("origin",entry.progress().awakenedByName().isBlank()?text("unknown"):Component.literal(entry.progress().awakenedByName())).getString()
                    +(favorite?"\n"+text("favorite_locked").getString():""))));
                // Favorites cannot be offered; the server checks it again.
                offerButton.active=!favorite;
                buttons.add(offerButton);
            }
            button("previous",x+8,y+h-49,84,()-> {page=Math.max(0,page-1);seen=-1;});
            button("next",x+w-98,y+h-49,90,()-> {page=Math.min(Math.max(0,(box.size()-1)/rows),page+1);seen=-1;});
        } else if(s.phase()==3) {
            button("choose",x+12,y+h-51,w/2-18,()-> {choosing=true;page=0;seen=-1;});
            if(s.own()!=null &&s.other()!=null) {
                boolean finalStep=s.ownReady() &&s.otherReady();
                button(finalStep?"confirm":"ready",x+w-146,y+h-26,138,()->send(finalStep?C2SPrizmodTrade.CONFIRM:C2SPrizmodTrade.READY,null,null));
                buttons.getLast().active=finalStep?!s.ownConfirmed():!s.ownReady();
            }
        }
    }
    public boolean mouseClicked(double mx,double my,int key) {for(var b:buttons)if(b.mouseClicked(mx,my,key))return true;return true;}
    public void render(GuiGraphics g,int width,int height,int mx,int my,float partial) {
        var mc=Minecraft.getInstance();var s=ClientTradeState.state;
        if(seen!=ClientTradeState.revision ||oldWidth!=width ||oldHeight!=height)rebuild(width,height);
        g.fill(0,0,width,height,0xb0081017);DeviceUi.frame(g,x,y,w,h);
        g.fill(x+5,y+5,x+w-5,y+28,0xff30434a);
        g.drawCenteredString(mc.font,text("title"),x+w/2,y+12,0xffd0eee4);
        if(s==null)g.drawCenteredString(mc.font,text("loading"),x+w/2,y+55,0xffb7ced0);
        else if(s.phase()==3 &&!choosing) {
            int col=(w-30)/2;
            g.fill(x+10,y+38,x+10+col,y+h-58,0xff182c36);
            g.fill(x+20+col,y+38,x+w-10,y+h-58,0xff182c36);
            offer(g,s.own(),text("you"),x+17,y+44,col-14,s.ownReady(),s.ownConfirmed());
            offer(g,s.other(),Component.literal(s.partner()),x+27+col,y+44,col-14,s.otherReady(),s.otherConfirmed());
            g.drawString(mc.font,text("two_steps"),x+12,y+h-70,0xff99b4c3,false);
        } else {
            String key=choosing?"storage_only":switch(s.phase()) {case 0->s.nearby().isEmpty()?"no_players":"nearby";case 1->"waiting";case 2->"incoming";case 4->"complete";default->"cancelled";};
            g.drawWordWrap(mc.font,text(key,s.partner()),x+16,y+38,w-32,0xffb7ced0);
            if(s.phase()==0 &&!s.message().isEmpty())g.drawString(mc.font,text(s.message()),x+16,y+52,0xffe6b28b,false);
        }
        for(var b:buttons)b.render(g,mx,my,partial);
    }
    private void offer(GuiGraphics g,S2CPrizmodSnapshot.Entry e,Component owner,int px,int py,int width,boolean ready,boolean confirmed) {
        var font=Minecraft.getInstance().font;
        g.drawString(font,Component.literal(font.plainSubstrByWidth(owner.getString(),width)),px,py,0xff9cdbf7,false);
        if(e==null) {g.drawWordWrap(font,text("empty"),px,py+23,width,0xff9bb0ba);return;}
        var lines=List.of(species(e.species()),text("level",e.level(),e.color()),
            text("stats",e.hpCur(),e.hp(),e.atk(),e.def()),
            text("origin",e.progress().awakenedByName().isBlank()?text("unknown"):Component.literal(e.progress().awakenedByName())),
            text("quality",e.progress().quality()<0?text("unknown"):Component.literal(e.progress().quality()+"%"),e.progress().crown()?text("yes"):text("no")),
            text(confirmed?"confirmed":ready?"is_ready":"review"));
        int row=py+18;for(var line:lines) {
            var wrapped=font.split(line,width);g.drawWordWrap(font,line,px,row,width,0xffd1dce4);row+=wrapped.size()*9+5;
        }
    }
}
